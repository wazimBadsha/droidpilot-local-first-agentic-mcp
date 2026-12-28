// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import crypto from 'node:crypto';
import { DroidPilotError, ErrorCode, constantTimeEqual, hashStepPayload } from '../contracts/types.mjs';

const DEFAULT_TTL_MS = 5 * 60 * 1000;

/**
 * Single-use, expiring approval vault binding human authorization to SHA-256 payload digests.
 */
export class ApprovalVault {
  /** @param {{ ttlMs?: number, now?: () => number }} [options] */
  constructor(options = {}) {
    this.ttlMs = options.ttlMs ?? DEFAULT_TTL_MS;
    this.now = options.now ?? (() => Date.now());
    /** @type {Map<string, object>} */
    this.records = new Map();
  }

  /**
   * Creates a pending approval request for a consequential step.
   * @param {object} step
   * @param {string} reason
   */
  issue(step, reason) {
    const id = crypto.randomBytes(16).toString('hex');
    const createdAt = this.now();
    const record = {
      id,
      stepId: step.id,
      tool: step.tool,
      targetApp: step.targetApp ?? null,
      deviceId: step.deviceId ?? null,
      riskTier: step.riskTier,
      summary: step.summary,
      payloadHash: hashStepPayload(step),
      reason,
      status: 'PENDING',
      createdAt,
      expiresAt: createdAt + this.ttlMs,
      decidedBy: null,
      decidedAt: null,
      consumedAt: null,
    };
    this.records.set(id, record);
    return { ...record };
  }

  /**
   * Approves a pending request only when the supplied SHA-256 hash matches verbatim.
   * @param {string} approvalId
   * @param {string} expectedPayloadHash
   * @param {string} [approver]
   */
  approve(approvalId, expectedPayloadHash, approver = 'human') {
    const record = this.#requireActive(approvalId);
    if (record.status !== 'PENDING') {
      throw new DroidPilotError(
        ErrorCode.APPROVAL_REQUIRED,
        `Approval '${approvalId}' cannot be approved from state '${record.status}'.`,
      );
    }
    if (!constantTimeEqual(record.payloadHash, expectedPayloadHash)) {
      record.status = 'DENIED';
      record.decidedAt = this.now();
      throw new DroidPilotError(
        ErrorCode.APPROVAL_TAMPERED,
        `Approval '${approvalId}' payload hash mismatch; request denied.`,
      );
    }
    record.status = 'APPROVED';
    record.decidedBy = String(approver || 'human');
    record.decidedAt = this.now();
    return { ...record };
  }

  /**
   * Denies/revokes a pending or approved request before execution.
   * @param {string} approvalId
   * @param {string} [approver]
   */
  deny(approvalId, approver = 'human') {
    const record = this.records.get(approvalId);
    if (!record) {
      throw new DroidPilotError(ErrorCode.APPROVAL_REQUIRED, `Approval '${approvalId}' not found.`);
    }
    if (record.status === 'CONSUMED') {
      throw new DroidPilotError(ErrorCode.APPROVAL_REQUIRED, `Approval '${approvalId}' was already consumed.`);
    }
    record.status = 'DENIED';
    record.decidedBy = String(approver || 'human');
    record.decidedAt = this.now();
    return { ...record };
  }

  /**
   * Atomically verifies and consumes an approval bound to `step`.
   * @param {string} approvalId
   * @param {object} step
   */
  consume(approvalId, step) {
    const record = this.#requireActive(approvalId);
    if (record.status !== 'APPROVED') {
      throw new DroidPilotError(
        ErrorCode.APPROVAL_REQUIRED,
        `Approval '${approvalId}' is not APPROVED (status: ${record.status}).`,
      );
    }
    const currentHash = hashStepPayload(step);
    if (!constantTimeEqual(record.payloadHash, currentHash)) {
      record.status = 'DENIED';
      throw new DroidPilotError(
        ErrorCode.APPROVAL_TAMPERED,
        `Approval '${approvalId}' does not match current step payload hash.`,
      );
    }
    record.status = 'CONSUMED';
    record.consumedAt = this.now();
    return { ...record };
  }

  /** Lists non-secret approval summaries with live expiry projection. */
  list() {
    const now = this.now();
    return Array.from(this.records.values()).map((r) => ({
      ...r,
      status: r.status === 'PENDING' && now > r.expiresAt ? 'EXPIRED' : r.status,
    }));
  }

  #requireActive(approvalId) {
    const record = this.records.get(approvalId);
    if (!record) {
      throw new DroidPilotError(ErrorCode.APPROVAL_REQUIRED, `Approval '${approvalId}' not found.`);
    }
    if (this.now() > record.expiresAt && record.status !== 'CONSUMED') {
      record.status = 'EXPIRED';
      throw new DroidPilotError(ErrorCode.APPROVAL_EXPIRED, `Approval '${approvalId}' expired.`);
    }
    return record;
  }
}
