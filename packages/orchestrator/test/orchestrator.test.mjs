// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import assert from 'node:assert/strict';
import http from 'node:http';
import { after, before, describe, it } from 'node:test';
import {
  HttpMcpClient,
  RiskTier,
  WorkflowRuntime,
  hashStepPayload,
  probeEndpointHealth,
} from '../src/index.mjs';

describe('WorkflowRuntime + HttpMcpClient end-to-end', () => {
  let server;
  let baseUrl;
  let screenState = 'Inbox: 2 unread messages';
  let callLog = [];

  before(async () => {
    server = http.createServer(async (req, res) => {
      if (req.headers.authorization !== 'Bearer test-token-123') {
        res.writeHead(401, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({ error: 'unauthorized' }));
        return;
      }
      const chunks = [];
      for await (const chunk of req) chunks.push(chunk);
      const body = JSON.parse(Buffer.concat(chunks).toString('utf8'));
      callLog.push({ method: body.method, name: body.params?.name });

      let result;
      if (body.method === 'initialize') {
        result = { protocolVersion: '2025-03-26', serverInfo: { name: 'mock-droidpilot', version: '2.0.0' } };
      } else if (body.method === 'tools/call') {
        const tool = body.params?.name;
        if (tool === 'screen_snapshot') {
          result = { content: [{ type: 'text', text: screenState }], isError: false };
        } else if (tool === 'input_draft_text') {
          screenState = `Draft: ${body.params.arguments?.text ?? ''}`;
          result = { content: [{ type: 'text', text: 'draft inserted' }], isError: false };
        } else if (tool === 'gesture_tap') {
          // Simulate stale screen (no change) when label === 'NoOp'
          if (body.params.arguments?.label !== 'NoOp') {
            screenState = 'Sent confirmation visible';
          }
          result = { content: [{ type: 'text', text: 'tapped' }], isError: false };
        } else {
          result = { content: [{ type: 'text', text: 'ok' }], isError: false };
        }
      }
      res.writeHead(200, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ jsonrpc: '2.0', id: body.id, result }));
    });
    await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
    const addr = server.address();
    baseUrl = `http://127.0.0.1:${addr.port}`;
  });

  after(() => server?.close());

  it('probes endpoint health cleanly without leaking bearer token', async () => {
    const health = await probeEndpointHealth({ baseUrl, bearerToken: 'test-token-123' });
    assert.equal(health.ok, true);
    assert.equal(health.protocolVersion, '2025-03-26');
    assert.equal(health.isLoopback, true);
    assert.equal(JSON.stringify(health).includes('test-token-123'), false);
  });

  it('halts at unapproved consequential step, executes after hash-bound approval, and skips duplicates', async () => {
    screenState = 'Inbox: 2 unread messages';
    callLog = [];
    const client = new HttpMcpClient({ baseUrl, bearerToken: 'test-token-123' });
    const runtime = new WorkflowRuntime({ mcpClient: client });
    const plan = runtime.plan('Review WhatsApp messages and draft a reply');

    // First execute stops at draft checkpoint
    const paused = await runtime.execute(plan.planId, { callerId: 'agent-a' });
    assert.equal(paused.status, 'AWAITING_APPROVAL');
    assert.equal(paused.steps[0].status, 'VERIFIED');
    assert.equal(paused.steps[1].status, 'AWAITING_APPROVAL');

    // Approve both draft and send checkpoints using exact hashes
    for (const cp of plan.approvalCheckpoints) {
      runtime.approveStep(cp.approvalId, cp.payloadHash, 'badhusha');
    }

    const done = await runtime.execute(plan.planId, { callerId: 'agent-a' });
    assert.equal(done.status, 'COMPLETED');
    assert.equal(done.steps[0].status, 'DUPLICATE_SKIPPED');
    assert.equal(done.steps[1].status, 'VERIFIED');
    assert.equal(done.steps[2].status, 'VERIFIED');

    // Re-running same plan for same caller skips already-executed steps
    const replay = await runtime.execute(plan.planId, { callerId: 'agent-a' });
    assert.equal(replay.steps.every((s) => s.status === 'DUPLICATE_SKIPPED'), true);
  });

  it('halts with STALE_UI instead of claiming success when screen fingerprint is unchanged', async () => {
    screenState = 'Static screen';
    const client = new HttpMcpClient({ baseUrl, bearerToken: 'test-token-123' });
    const runtime = new WorkflowRuntime({ mcpClient: client });
    const plan = runtime.plan('Tap noop button', {
      customSteps: [
        {
          id: 'tap-noop',
          tool: 'gesture_tap',
          targetApp: 'com.example.demo',
          args: { label: 'NoOp' },
          riskTier: RiskTier.STATE_CHANGE,
          summary: 'Tap button that fails to transition UI.',
          expect: { screenMustChange: true },
        },
      ],
    });
    const cp = plan.approvalCheckpoints[0];
    runtime.approveStep(cp.approvalId, cp.payloadHash, 'badhusha');
    const report = await runtime.execute(plan.planId, { callerId: 'agent-b' });
    assert.equal(report.status, 'HALTED_STALE_UI');
    assert.equal(report.steps[0].status, 'STALE_UI');
    assert.equal(report.steps[0].staleDetected, true);
  });

  it('produces deterministic payload hashes regardless of key ordering', () => {
    const a = hashStepPayload({ id: 's1', tool: 'input_draft_text', args: { b: 2, a: 1 } });
    const b = hashStepPayload({ id: 's1', tool: 'input_draft_text', args: { a: 1, b: 2 } });
    assert.equal(a, b);
  });
});
