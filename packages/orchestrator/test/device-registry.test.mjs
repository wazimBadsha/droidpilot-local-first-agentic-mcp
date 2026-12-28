// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import { DeviceRegistry, WorkflowRuntime } from '../src/index.mjs';

describe('DeviceRegistry', () => {
  it('registers devices without leaking secrets and enforces per-device policies', () => {
    const registry = new DeviceRegistry();
    const summary = registry.register({
      id: 'work-phone',
      label: 'Work Pixel',
      endpoint: 'https://work.example.invalid/mcp',
      tokenEnvVar: 'DROIDPILOT_WORK_TOKEN',
      policyOverrides: { denylistPackages: ['com.corp.internal'] },
    });
    assert.equal(summary.usesHttps, true);
    assert.equal(summary.origin, 'https://work.example.invalid');
    assert.equal(summary.tokenEnvVar, 'DROIDPILOT_WORK_TOKEN');

    const runtime = new WorkflowRuntime({ deviceRegistry: registry });
    const plan = runtime.plan('Open internal tool', {
      deviceId: 'work-phone',
      customSteps: [
        { id: 's1', tool: 'screen_snapshot', targetApp: 'com.corp.internal', args: {}, summary: 'Read corp app' },
      ],
    });
    assert.equal(plan.steps[0].policy.allowed, false);
  });

  it('rejects invalid device IDs or unsupported URL protocols', () => {
    const registry = new DeviceRegistry();
    assert.throws(() => registry.register({ id: 'bad id!', label: 'x', endpoint: 'http://127.0.0.1:8787' }));
    assert.throws(() => registry.register({ id: 'ftp-dev', label: 'x', endpoint: 'ftp://example.com' }));
  });
});
