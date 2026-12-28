// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import readline from 'node:readline';
import { WorkflowRuntime } from '../core/workflow-runtime.mjs';
import { DEFAULT_PROTOCOL_VERSION, HttpMcpClient } from './http-mcp-client.mjs';

export const GATEWAY_TOOLS = Object.freeze([
  {
    name: 'workflow_plan',
    description: 'Plan a read-only-first Android workflow with explicit approval checkpoints.',
    inputSchema: {
      type: 'object',
      properties: { goal: { type: 'string' }, device_id: { type: 'string' } },
      required: ['goal'],
    },
  },
  {
    name: 'workflow_approve',
    description: 'Approve a pending workflow step bound to its SHA-256 payload hash.',
    inputSchema: {
      type: 'object',
      properties: {
        approval_id: { type: 'string' },
        payload_hash: { type: 'string' },
        approver: { type: 'string' },
      },
      required: ['approval_id', 'payload_hash'],
    },
  },
  {
    name: 'workflow_execute',
    description: 'Execute a planned workflow with policy enforcement, idempotency, and verification.',
    inputSchema: {
      type: 'object',
      properties: {
        plan_id: { type: 'string' },
        caller_id: { type: 'string' },
        dry_run: { type: 'boolean' },
      },
      required: ['plan_id'],
    },
  },
  {
    name: 'workflow_cancel',
    description: 'Immediately cancel an active workflow run.',
    inputSchema: {
      type: 'object',
      properties: { run_id: { type: 'string' } },
      required: ['run_id'],
    },
  },
  {
    name: 'workflow_report',
    description: 'Retrieve the redacted evidence report for a workflow run.',
    inputSchema: {
      type: 'object',
      properties: { run_id: { type: 'string' } },
      required: ['run_id'],
    },
  },
  {
    name: 'device_list',
    description: 'List registered target Android devices without exposing credentials.',
    inputSchema: { type: 'object', properties: {} },
  },
]);

/**
 * Handles a single parsed JSON-RPC 2.0 request against `runtime`.
 * @param {object} req
 * @param {WorkflowRuntime} runtime
 */
export async function handleGatewayRequest(req, runtime) {
  const { id, method, params } = req ?? {};
  if (method === 'initialize') {
    return {
      jsonrpc: '2.0',
      id,
      result: {
        protocolVersion: DEFAULT_PROTOCOL_VERSION,
        capabilities: { tools: { listChanged: false } },
        serverInfo: { name: 'droidpilot-orchestrator', version: '2.0.0' },
      },
    };
  }
  if (method === 'tools/list') {
    return { jsonrpc: '2.0', id, result: { tools: GATEWAY_TOOLS } };
  }
  if (method === 'tools/call') {
    const name = params?.name;
    const args = params?.arguments ?? {};
    let output;
    if (name === 'workflow_plan') output = runtime.plan(args.goal, { deviceId: args.device_id ?? null });
    else if (name === 'workflow_approve')
      output = runtime.approveStep(args.approval_id, args.payload_hash, args.approver ?? 'human');
    else if (name === 'workflow_execute')
      output = await runtime.execute(args.plan_id, {
        callerId: args.caller_id ?? 'stdio-agent',
        dryRun: args.dry_run ?? !runtime.mcpClient,
      });
    else if (name === 'workflow_cancel') output = { cancelled: runtime.cancelRun(args.run_id) };
    else if (name === 'workflow_report') output = runtime.getReport(args.run_id);
    else if (name === 'device_list') output = runtime.devices.list();
    else {
      return {
        jsonrpc: '2.0',
        id,
        result: { content: [{ type: 'text', text: `Unknown tool: ${name}` }], isError: true },
      };
    }
    return {
      jsonrpc: '2.0',
      id,
      result: { content: [{ type: 'text', text: JSON.stringify(output, null, 2) }], isError: false },
    };
  }
  if (typeof method === 'string' && method.startsWith('notifications/')) return null;
  return { jsonrpc: '2.0', id, error: { code: -32601, message: `Method not found: ${method}` } };
}

/**
 * Starts the stdio MCP gateway using DROIDPILOT_MCP_URL / DROIDPILOT_MCP_TOKEN env vars.
 */
export function startStdioGateway() {
  const mcpClient =
    process.env.DROIDPILOT_MCP_URL && process.env.DROIDPILOT_MCP_TOKEN
      ? new HttpMcpClient({
          baseUrl: process.env.DROIDPILOT_MCP_URL,
          bearerToken: process.env.DROIDPILOT_MCP_TOKEN,
        })
      : null;
  const runtime = new WorkflowRuntime({ mcpClient });
  const rl = readline.createInterface({ input: process.stdin, crlfDelay: Infinity });
  const write = (msg) => process.stdout.write(`${JSON.stringify(msg)}\n`);

  rl.on('line', async (line) => {
    if (!line.trim()) return;
    let req;
    try {
      req = JSON.parse(line);
    } catch {
      write({ jsonrpc: '2.0', id: null, error: { code: -32700, message: 'Parse error' } });
      return;
    }
    try {
      const response = await handleGatewayRequest(req, runtime);
      if (response) write(response);
    } catch (err) {
      write({
        jsonrpc: '2.0',
        id: req.id ?? null,
        result: { content: [{ type: 'text', text: String(err.message ?? err) }], isError: true },
      });
    }
  });
}
