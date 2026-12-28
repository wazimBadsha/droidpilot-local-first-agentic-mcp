// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import { RiskTier } from '../contracts/types.mjs';

export const DEFAULT_PROTOCOL_VERSION = '2025-03-26';
const DEFAULT_TIMEOUT_MS = 20_000;
const MAX_READ_RETRIES = 2;

/**
 * Normalizes a base server URL to `<base>/mcp`.
 * @param {string} baseUrl
 */
export function normalizeMcpEndpoint(baseUrl) {
  const trimmed = String(baseUrl ?? '').trim().replace(/\/+$/, '');
  if (!trimmed) throw new Error('MCP endpoint URL is required.');
  const parsed = new URL(trimmed);
  if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') {
    throw new Error(`Unsupported MCP URL protocol: ${parsed.protocol}`);
  }
  return parsed.pathname.endsWith('/mcp') ? parsed.toString() : `${trimmed}/mcp`;
}

/**
 * Parses direct JSON-RPC responses or Streamable HTTP SSE (`data: {...}`) bodies.
 * @param {string} bodyText
 * @param {string} [contentType]
 */
export function parseMcpResponseBody(bodyText, contentType = '') {
  const text = String(bodyText ?? '').trim();
  if (!text) return null;
  if (contentType.includes('text/event-stream') || text.startsWith('event:') || text.startsWith('data:')) {
    const frames = text
      .split(/\r?\n/)
      .filter((line) => line.startsWith('data:'))
      .map((line) => line.slice(5).trim())
      .filter(Boolean);
    for (let i = frames.length - 1; i >= 0; i--) {
      const parsed = JSON.parse(frames[i]);
      if (parsed && ('result' in parsed || 'error' in parsed)) return parsed;
    }
    throw new Error('SSE stream contained no JSON-RPC result or error frame.');
  }
  return JSON.parse(text);
}

/**
 * Streamable HTTP MCP client (`2025-03-26`).
 * Strictly retries READ_ONLY operations only (max 2 retries); mutations execute at most once.
 */
export class HttpMcpClient {
  /**
   * @param {{
   *   baseUrl: string,
   *   bearerToken?: string,
   *   timeoutMs?: number,
   *   fetchImpl?: typeof fetch,
   *   protocolVersion?: string,
   * }} options
   */
  constructor(options) {
    this.endpoint = normalizeMcpEndpoint(options.baseUrl);
    this.bearerToken = options.bearerToken ?? '';
    this.timeoutMs = options.timeoutMs ?? DEFAULT_TIMEOUT_MS;
    this.fetchImpl = options.fetchImpl ?? globalThis.fetch;
    this.protocolVersion = options.protocolVersion ?? DEFAULT_PROTOCOL_VERSION;
    this.nextId = 1;
  }

  /** @param {AbortSignal} [signal] */
  async initialize(signal) {
    return this.request(
      'initialize',
      {
        protocolVersion: this.protocolVersion,
        capabilities: {},
        clientInfo: { name: 'droidpilot-orchestrator', version: '2.0.0' },
      },
      { readOnly: true, signal },
    );
  }

  /** @param {AbortSignal} [signal] */
  async listTools(signal) {
    return this.request('tools/list', {}, { readOnly: true, signal });
  }

  /**
   * @param {string} toolName
   * @param {object} [args]
   * @param {{ riskTier?: string, signal?: AbortSignal }} [options]
   */
  async callTool(toolName, args = {}, options = {}) {
    const readOnly = options.riskTier === RiskTier.READ_ONLY;
    const result = await this.request(
      'tools/call',
      { name: toolName, arguments: args },
      { readOnly, signal: options.signal },
    );
    const content = Array.isArray(result?.content) ? result.content : [];
    const text = content
      .filter((c) => c && c.type === 'text' && typeof c.text === 'string')
      .map((c) => c.text)
      .join('\n');
    return {
      isError: Boolean(result?.isError),
      text,
      content,
    };
  }

  /**
   * @param {string} method
   * @param {object} params
   * @param {{ readOnly?: boolean, signal?: AbortSignal }} [options]
   */
  async request(method, params, options = {}) {
    const maxAttempts = options.readOnly ? 1 + MAX_READ_RETRIES : 1;
    let lastError = null;

    for (let attempt = 1; attempt <= maxAttempts; attempt++) {
      if (options.signal?.aborted) {
        throw new Error(`MCP request '${method}' cancelled.`);
      }
      const id = this.nextId++;
      const headers = {
        'Content-Type': 'application/json',
        Accept: 'application/json, text/event-stream',
      };
      if (this.bearerToken) headers.Authorization = `Bearer ${this.bearerToken}`;

      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(new Error('Request timed out')), this.timeoutMs);
      const onAbort = () => controller.abort(options.signal.reason);
      options.signal?.addEventListener('abort', onAbort, { once: true });

      try {
        const res = await this.fetchImpl(this.endpoint, {
          method: 'POST',
          headers,
          body: JSON.stringify({ jsonrpc: '2.0', id, method, params }),
          signal: controller.signal,
        });
        if (!res.ok) {
          const retryable = res.status >= 500 || res.status === 429;
          const err = new Error(`MCP HTTP ${res.status} on '${method}'`);
          if (!options.readOnly || !retryable || attempt === maxAttempts) throw err;
          lastError = err;
          continue;
        }
        const body = await res.text();
        const rpc = parseMcpResponseBody(body, res.headers.get('content-type') ?? '');
        if (!rpc) throw new Error(`Empty MCP response on '${method}'.`);
        if (rpc.error) throw new Error(`MCP JSON-RPC ${rpc.error.code}: ${rpc.error.message}`);
        return rpc.result;
      } catch (err) {
        lastError = err;
        if (options.signal?.aborted || !options.readOnly || attempt === maxAttempts) throw err;
      } finally {
        clearTimeout(timer);
        options.signal?.removeEventListener('abort', onAbort);
      }
    }
    throw lastError ?? new Error(`MCP request '${method}' failed.`);
  }
}
