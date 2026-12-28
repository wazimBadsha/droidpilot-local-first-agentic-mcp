// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import assert from 'node:assert/strict';
import http from 'node:http';
import { after, before, describe, it } from 'node:test';
import {
  ErrorCode,
  HttpMcpClient,
  RiskTier,
  WorkflowRuntime,
  probeEndpointHealth,
} from '../src/index.mjs';

describe('Full Lifecycle Integration (init, discovery, permissions, approvals, cancel, verify)', () => {
  let server;
  let baseUrl;
  let screen = 'Home screen ready';
  let slowMode = false;

  before(async () => {
    server = http.createServer(async (req, res) => {
      if (req.url === '/health') {
        res.writeHead(200, {
          'Content-Type': 'application/json',
          'X-Content-Type-Options': 'nosniff',
        });
        res.end(JSON.stringify({ ok: true }));
        return;
      }
      if (req.headers.authorization !== 'Bearer integration-token-456') {
        res.writeHead(401, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: 'DP_AUTH_REQUIRED' }));
        return;
      }
      const chunks = [];
      for await (const c of req) chunks.push(c);
      const rpc = JSON.parse(Buffer.concat(chunks).toString('utf8'));
      if (slowMode) {
        await new Promise((r) => setTimeout(r, 200));
      }
      let result;
      if (rpc.method === 'initialize') {
        result = { protocolVersion: '2025-03-26', serverInfo: { name: 'droidpilot-android', version: '2.0.0' } };
      } else if (rpc.method === 'tools/list') {
        result = {
          tools: [
            { name: 'screen_snapshot', description: 'Snapshot' },
            { name: 'gesture_tap', description: 'Tap' },
            { name: 'input_draft_text', description: 'Draft' },
          ],
        };
      } else if (rpc.method === 'tools/call') {
        const name = rpc.params?.name;
        if (name === 'screen_snapshot') {
          result = { content: [{ type: 'text', text: screen }], isError: false };
        } else if (name === 'input_draft_text') {
          screen = `Composed: ${rpc.params?.arguments?.text}`;
          result = { content: [{ type: 'text', text: 'draft ok' }], isError: false };
        } else if (name === 'gesture_tap') {
          screen = 'Submitted state';
          result = { content: [{ type: 'text', text: 'tap ok' }], isError: false };
        } else {
          result = { content: [{ type: 'text', text: 'DP_POLICY_DENIED' }], isError: true };
        }
      }
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ jsonrpc: '2.0', id: rpc.id, result }));
    });
    await new Promise((r) => server.listen(0, '127.0.0.1', r));
    baseUrl = `http://127.0.0.1:${server.address().port}`;
  });

  after(() => server?.close());

  it('discovers tools, enforces policy block, supports cancellation, and detects idempotency conflict', async () => {
    const health = await probeEndpointHealth({ baseUrl, bearerToken: 'integration-token-456' });
    assert.equal(health.ok, true);
    assert.equal(health.serverName, 'droidpilot-android');

    const client = new HttpMcpClient({ baseUrl, bearerToken: 'integration-token-456' });
    const tools = await client.listTools();
    assert.equal(tools.tools.some((t) => t.name === 'screen_snapshot'), true);

    const runtime = new WorkflowRuntime({ mcpClient: client });
    // Blocked sensitive app + high-blast tool
    const blockedPlan = runtime.plan('Attempt blocked operations', {
      customSteps: [
        { id: 'b1', tool: 'shell_execute', targetApp: 'com.example.app', args: {}, summary: 'Blocked shell' },
        { id: 'b2', tool: 'screen_snapshot', targetApp: 'dev.badhusha.droidpilot', args: {}, summary: 'Blocked self' },
      ],
    });
    const blockedReport = await runtime.execute(blockedPlan.planId, { callerId: 'c-int' });
    assert.equal(blockedReport.status, 'PARTIAL_BLOCKED');
    assert.equal(blockedReport.counts.BLOCKED, 2);

    // Payload-tamper rejection
    const tamperPlan = runtime.plan('Draft text', {
      customSteps: [
        { id: 't1', tool: 'input_draft_text', targetApp: 'com.example.notes', args: { text: 'Hello' }, riskTier: RiskTier.DRAFT, summary: 'Draft' },
      ],
    });
    const cp = tamperPlan.approvalCheckpoints[0];
    assert.throws(
      () => runtime.approveStep(cp.approvalId, 'f'.repeat(64), 'human'),
      (err) => err.code === ErrorCode.APPROVAL_TAMPERED,
    );

    // Cancellation mid-run using AbortController
    slowMode = true;
    const cancelPlan = runtime.plan('Cancel me', {
      customSteps: [
        { id: 'slow-1', tool: 'screen_snapshot', targetApp: 'com.example.notes', args: {}, riskTier: RiskTier.READ_ONLY, summary: 'Slow read' },
        { id: 'slow-2', tool: 'screen_snapshot', targetApp: 'com.example.notes', args: {}, riskTier: RiskTier.READ_ONLY, summary: 'Second read' },
      ],
    });
    const execPromise = runtime.execute(cancelPlan.planId, { callerId: 'c-cancel' });
    setTimeout(() => {
      for (const runId of runtime.activeRuns.keys()) runtime.cancelRun(runId);
    }, 30);
    await assert.rejects(execPromise, /cancelled|abort/i);
    slowMode = false;

    // Idempotency payload conflict detection
    const idemPlan1 = runtime.plan('First run', {
      customSteps: [
        { id: 'idem-step', tool: 'screen_snapshot', targetApp: 'com.example.notes', args: { view: 'a' }, riskTier: RiskTier.READ_ONLY, summary: 'Read A' },
      ],
    });
    const r1 = await runtime.execute(idemPlan1.planId, { callerId: 'c-idem' });
    assert.equal(r1.status, 'COMPLETED');

    const idemPlan2 = runtime.plan('Mutated args with same stepId', {
      customSteps: [
        { id: 'idem-step', tool: 'screen_snapshot', targetApp: 'com.example.notes', args: { view: 'b' }, riskTier: RiskTier.READ_ONLY, summary: 'Read B' },
      ],
    });
    const r2 = await runtime.execute(idemPlan2.planId, { callerId: 'c-idem' });
    assert.equal(r2.status, 'FAILED');
    assert.equal(r2.steps[0].evidence.includes('Idempotency conflict'), true);
  });
});
