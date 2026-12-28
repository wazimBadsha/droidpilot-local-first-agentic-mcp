// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import { GATEWAY_TOOLS, WorkflowRuntime, handleGatewayRequest } from '../src/index.mjs';

describe('Stdio MCP Gateway', () => {
  it('supports initialize, tools/list, workflow_plan, device_list, and unknown method errors', async () => {
    const runtime = new WorkflowRuntime();
    runtime.devices.register({ id: 'pixel-7a', label: 'Pixel 7a', endpoint: 'http://127.0.0.1:8787' });

    const init = await handleGatewayRequest({ jsonrpc: '2.0', id: 1, method: 'initialize' }, runtime);
    assert.equal(init.result.protocolVersion, '2025-03-26');
    assert.equal(init.result.serverInfo.name, 'droidpilot-orchestrator');

    const listed = await handleGatewayRequest({ jsonrpc: '2.0', id: 2, method: 'tools/list' }, runtime);
    assert.equal(listed.result.tools.length, GATEWAY_TOOLS.length);

    const devices = await handleGatewayRequest(
      { jsonrpc: '2.0', id: 3, method: 'tools/call', params: { name: 'device_list', arguments: {} } },
      runtime,
    );
    const parsedDevices = JSON.parse(devices.result.content[0].text);
    assert.equal(parsedDevices.length, 1);
    assert.equal(parsedDevices[0].id, 'pixel-7a');

    const planned = await handleGatewayRequest(
      {
        jsonrpc: '2.0',
        id: 4,
        method: 'tools/call',
        params: { name: 'workflow_plan', arguments: { goal: 'Check calendar conflicts', device_id: 'pixel-7a' } },
      },
      runtime,
    );
    const planObj = JSON.parse(planned.result.content[0].text);
    assert.equal(planObj.deviceId, 'pixel-7a');
    assert.equal(planObj.readOnlyDefault, true);

    const unknown = await handleGatewayRequest({ jsonrpc: '2.0', id: 5, method: 'nonexistent/method' }, runtime);
    assert.equal(unknown.error.code, -32601);
  });
});
