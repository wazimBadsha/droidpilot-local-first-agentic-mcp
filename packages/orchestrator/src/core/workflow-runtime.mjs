// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import crypto from 'node:crypto';
import { ApprovalVault } from '../approval/approval-vault.mjs';
import { AuditTrail } from '../audit/audit-trail.mjs';
import { RiskTier } from '../contracts/types.mjs';
import { IdempotencyLedger } from '../execution/idempotency-ledger.mjs';
import { decomposeGoal } from '../planner/workflow-planner.mjs';
import { evaluatePolicy, frameUntrustedContent } from '../policy/policy-engine.mjs';
import { computeScreenFingerprint, verifyPostcondition } from '../verification/state-verifier.mjs';
import { DeviceRegistry } from './device-registry.mjs';

/**
 * Coordinates planning, policy enforcement, payload-bound approvals, idempotency,
 * stale-screen detection, multi-device routing, cancellation, and redacted audit reports.
 */
export class WorkflowRuntime {
  /**
   * @param {{
   *   mcpClient?: { callTool: Function } | null,
   *   policyConfig?: object,
   *   approvalVault?: ApprovalVault,
   *   idempotencyLedger?: IdempotencyLedger,
   *   auditTrail?: AuditTrail,
   *   deviceRegistry?: DeviceRegistry,
   * }} [options]
   */
  constructor(options = {}) {
    this.mcpClient = options.mcpClient ?? null;
    this.policyConfig = options.policyConfig ?? {};
    this.approvals = options.approvalVault ?? new ApprovalVault();
    this.idempotency = options.idempotencyLedger ?? new IdempotencyLedger();
    this.audit = options.auditTrail ?? new AuditTrail();
    this.devices = options.deviceRegistry ?? new DeviceRegistry();
    /** @type {Map<string, object>} */
    this.plans = new Map();
    /** @type {Map<string, AbortController>} */
    this.activeRuns = new Map();
    /** @type {Map<string, object>} */
    this.reports = new Map();
  }

  /**
   * Produces a policy-evaluated execution plan without invoking device tools.
   * @param {string} goal
   * @param {{ deviceId?: string | null, customSteps?: object[] }} [options]
   */
  plan(goal, options = {}) {
    const deviceId = options.deviceId ?? null;
    const effectivePolicy = {
      ...this.policyConfig,
      ...(deviceId ? this.devices.resolvePolicy(deviceId) : {}),
    };
    const base = decomposeGoal(goal, { deviceId });
    const rawSteps = Array.isArray(options.customSteps)
      ? options.customSteps.map((s) => ({ deviceId, ...s }))
      : base.steps;

    const evaluatedSteps = rawSteps.map((step) => {
      const policy = evaluatePolicy(step, effectivePolicy);
      const enriched = { ...step, riskTier: policy.riskTier };
      const approval =
        policy.allowed && policy.requiresApproval
          ? this.approvals.issue(enriched, policy.reason)
          : null;
      return {
        ...enriched,
        policy,
        approval: approval
          ? {
              id: approval.id,
              payloadHash: approval.payloadHash,
              status: approval.status,
              expiresAt: approval.expiresAt,
            }
          : null,
      };
    });

    const plan = {
      ...base,
      steps: evaluatedSteps,
      approvalCheckpoints: evaluatedSteps
        .filter((s) => s.approval !== null)
        .map((s) => ({
          stepId: s.id,
          approvalId: s.approval.id,
          payloadHash: s.approval.payloadHash,
          riskTier: s.riskTier,
          summary: s.summary,
        })),
    };
    this.plans.set(plan.planId, plan);
    this.audit.record('PLAN_CREATED', {
      planId: plan.planId,
      deviceId,
      goal: plan.goal,
      stepCount: evaluatedSteps.length,
      approvalCount: plan.approvalCheckpoints.length,
    });
    return plan;
  }

  /**
   * Grants a single-use approval bound to an exact SHA-256 payload digest.
   * @param {string} approvalId
   * @param {string} expectedPayloadHash
   * @param {string} [approver]
   */
  approveStep(approvalId, expectedPayloadHash, approver = 'human') {
    const record = this.approvals.approve(approvalId, expectedPayloadHash, approver);
    this.audit.record('APPROVAL_GRANTED', {
      approvalId: record.id,
      stepId: record.stepId,
      riskTier: record.riskTier,
      approver: record.decidedBy,
    });
    return record;
  }

  /** @param {string} runId */
  cancelRun(runId) {
    const controller = this.activeRuns.get(runId);
    if (!controller) return false;
    controller.abort(new Error('Cancelled by user'));
    this.audit.record('RUN_CANCELLED', { runId });
    return true;
  }

  /** @param {string} runId */
  getReport(runId) {
    return this.reports.get(runId) ?? null;
  }

  /**
   * Executes a planned workflow, enforcing policy, approvals, idempotency, and verification.
   * @param {string} planId
   * @param {{ callerId?: string, approvalTokens?: Record<string, string>, dryRun?: boolean }} [options]
   */
  async execute(planId, options = {}) {
    const plan = this.plans.get(planId);
    if (!plan) throw new Error(`Plan '${planId}' not found.`);
    const callerId = String(options.callerId ?? 'default-caller');
    const approvalTokens = options.approvalTokens ?? {};
    const dryRun = Boolean(options.dryRun);
    const effectivePolicy = {
      ...this.policyConfig,
      ...(plan.deviceId ? this.devices.resolvePolicy(plan.deviceId) : {}),
    };

    const runId = crypto.randomUUID();
    const controller = new AbortController();
    this.activeRuns.set(runId, controller);

    const stepResults = [];
    let overallStatus = 'COMPLETED';
    this.audit.record('RUN_STARTED', { runId, planId, deviceId: plan.deviceId, callerId, dryRun });

    try {
      for (const step of plan.steps) {
        if (controller.signal.aborted) {
          stepResults.push({ stepId: step.id, status: 'CANCELLED', evidence: 'Run cancelled before step started.' });
          overallStatus = 'CANCELLED';
          break;
        }

        const policy = evaluatePolicy(step, effectivePolicy);
        if (!policy.allowed) {
          stepResults.push({
            stepId: step.id,
            tool: step.tool,
            riskTier: policy.riskTier,
            status: 'BLOCKED',
            evidence: policy.reason,
          });
          this.audit.record('STEP_BLOCKED', { runId, stepId: step.id, tool: step.tool, reason: policy.reason });
          overallStatus = 'PARTIAL_BLOCKED';
          continue;
        }

        const idem = this.idempotency.check(callerId, step);
        if (idem.hit) {
          if (idem.payloadConflict) {
            stepResults.push({
              stepId: step.id,
              tool: step.tool,
              status: 'FAILED',
              evidence: 'Idempotency conflict: caller reused stepId with different payload digest.',
            });
            this.audit.record('STEP_IDEMPOTENCY_CONFLICT', { runId, stepId: step.id, callerId });
            overallStatus = 'FAILED';
            break;
          }
          stepResults.push({
            stepId: step.id,
            tool: step.tool,
            status: 'DUPLICATE_SKIPPED',
            evidence: 'Already executed for this caller with matching payload hash.',
            priorStatus: idem.outcome.status,
          });
          this.audit.record('STEP_DUPLICATE_SKIPPED', { runId, stepId: step.id, callerId });
          continue;
        }

        if (policy.requiresApproval) {
          const approvalId = approvalTokens[step.id] ?? step.approval?.id;
          if (!approvalId) {
            stepResults.push({
              stepId: step.id,
              tool: step.tool,
              riskTier: policy.riskTier,
              status: 'AWAITING_APPROVAL',
              evidence: 'Missing approval token for consequential action.',
            });
            this.audit.record('STEP_AWAITING_APPROVAL', { runId, stepId: step.id, tool: step.tool });
            overallStatus = 'AWAITING_APPROVAL';
            break;
          }
          try {
            if (!dryRun) {
              this.approvals.consume(approvalId, step);
            } else {
              const found = this.approvals.list().find((a) => a.id === approvalId);
              if (!found || found.status !== 'APPROVED') {
                throw new Error(`Approval '${approvalId}' is not APPROVED (status: ${found?.status ?? 'MISSING'}).`);
              }
            }
          } catch (err) {
            stepResults.push({
              stepId: step.id,
              tool: step.tool,
              riskTier: policy.riskTier,
              status: 'AWAITING_APPROVAL',
              evidence: err.message,
            });
            this.audit.record('STEP_APPROVAL_REJECTED', { runId, stepId: step.id, reason: err.message });
            overallStatus = 'AWAITING_APPROVAL';
            break;
          }
        }

        if (dryRun || !this.mcpClient) {
          stepResults.push({
            stepId: step.id,
            tool: step.tool,
            riskTier: policy.riskTier,
            status: 'UNVERIFIED',
            evidence: 'Dry-run mode: no device tool invoked.',
          });
          this.audit.record('STEP_DRY_RUN', { runId, stepId: step.id, tool: step.tool });
          continue;
        }

        let beforeFingerprint = null;
        if (policy.riskTier !== RiskTier.READ_ONLY) {
          const before = await this.mcpClient.callTool(
            'screen_snapshot',
            { includeScreenshot: false },
            { riskTier: RiskTier.READ_ONLY, signal: controller.signal },
          );
          if (!before.isError) beforeFingerprint = computeScreenFingerprint(before.text);
        }

        const result = await this.mcpClient.callTool(step.tool, step.args, {
          riskTier: policy.riskTier,
          signal: controller.signal,
        });

        let afterFingerprint = null;
        let afterScreenText = null;
        if (policy.riskTier !== RiskTier.READ_ONLY && !result.isError) {
          const after = await this.mcpClient.callTool(
            'screen_snapshot',
            { includeScreenshot: false },
            { riskTier: RiskTier.READ_ONLY, signal: controller.signal },
          );
          if (!after.isError) {
            afterScreenText = after.text;
            afterFingerprint = computeScreenFingerprint(after.text);
          }
        }

        const verdict = verifyPostcondition({
          step,
          beforeFingerprint,
          afterFingerprint,
          afterScreenText,
          toolError: result.isError,
          toolText: result.text,
        });

        const outcome = {
          stepId: step.id,
          tool: step.tool,
          riskTier: policy.riskTier,
          status: verdict.status,
          staleDetected: verdict.staleDetected,
          evidence: verdict.evidence,
          data: result.isError ? null : frameUntrustedContent(step.targetApp ?? step.tool, result.text.slice(0, 1200)),
        };
        stepResults.push(outcome);

        if (verdict.status === 'VERIFIED' || policy.riskTier !== RiskTier.READ_ONLY) {
          this.idempotency.record(callerId, step, outcome);
        }

        this.audit.record('STEP_EXECUTED', {
          runId,
          stepId: step.id,
          tool: step.tool,
          riskTier: policy.riskTier,
          status: verdict.status,
          staleDetected: verdict.staleDetected,
        });

        if (verdict.status === 'FAILED' || verdict.status === 'STALE_UI') {
          overallStatus = verdict.status === 'STALE_UI' ? 'HALTED_STALE_UI' : 'FAILED';
          break;
        }
      }
    } finally {
      this.activeRuns.delete(runId);
    }

    const report = this.audit.buildReport({
      runId,
      deviceId: plan.deviceId,
      goal: plan.goal,
      status: overallStatus,
      steps: stepResults,
    });
    this.reports.set(runId, report);
    this.audit.record('RUN_FINISHED', { runId, status: overallStatus, counts: report.counts });
    return report;
  }
}
