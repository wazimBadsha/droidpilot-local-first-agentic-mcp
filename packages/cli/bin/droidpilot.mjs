#!/usr/bin/env node
// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import {
  WorkflowRuntime,
  listWorkflowBlueprints,
  probeEndpointHealth,
  startStdioGateway,
} from '../../orchestrator/src/index.mjs';

const [, , command, ...rest] = process.argv;

async function main() {
  switch (command) {
    case 'plan': {
      const goal = rest.join(' ').trim();
      if (!goal) {
        console.error('Usage: droidpilot plan "<natural-language task>"');
        process.exit(1);
      }
      const runtime = new WorkflowRuntime();
      console.log(JSON.stringify(runtime.plan(goal), null, 2));
      break;
    }
    case 'workflows': {
      console.log(JSON.stringify(listWorkflowBlueprints(), null, 2));
      break;
    }
    case 'devices': {
      const url = process.env.DROIDPILOT_MCP_URL;
      const runtime = new WorkflowRuntime();
      if (url) {
        runtime.devices.register({
          id: 'default',
          label: 'Env-Configured Android Device',
          endpoint: url,
          tokenEnvVar: 'DROIDPILOT_MCP_TOKEN',
        });
      }
      console.log(JSON.stringify(runtime.devices.list(), null, 2));
      break;
    }
    case 'health': {
      const baseUrl = process.env.DROIDPILOT_MCP_URL;
      const bearerToken = process.env.DROIDPILOT_MCP_TOKEN;
      if (!baseUrl || !bearerToken) {
        console.error('Set DROIDPILOT_MCP_URL and DROIDPILOT_MCP_TOKEN environment variables.');
        process.exit(1);
      }
      const report = await probeEndpointHealth({ baseUrl, bearerToken });
      console.log(JSON.stringify(report, null, 2));
      break;
    }
    case 'stdio': {
      startStdioGateway();
      break;
    }
    case 'help':
    case '--help':
    case '-h':
    case undefined: {
      console.log('DroidPilot MCP CLI v2.0.0');
      console.log('Commands: plan "<goal>" | workflows | devices | health | stdio');
      break;
    }
    default: {
      console.error(`Unknown command '${command}'. Run 'droidpilot help' for usage.`);
      process.exit(1);
    }
  }
}

main().catch((err) => {
  console.error(`ERROR: ${err.message}`);
  process.exit(1);
});
