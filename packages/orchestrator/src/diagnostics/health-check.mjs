// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import { HttpMcpClient, normalizeMcpEndpoint } from '../transport/http-mcp-client.mjs';

/**
 * Probes an MCP endpoint's transport security, handshake, and advertised protocol version
 * without printing secrets or full private tunnel paths.
 * @param {{ baseUrl: string, bearerToken?: string, fetchImpl?: typeof fetch }} options
 */
export async function probeEndpointHealth(options) {
  const endpoint = normalizeMcpEndpoint(options.baseUrl);
  const parsed = new URL(endpoint);
  const isLoopback = ['127.0.0.1', 'localhost', '::1'].includes(parsed.hostname);
  const warnings = [];

  if (parsed.protocol === 'http:' && !isLoopback) {
    warnings.push('Plain HTTP used on non-loopback host; switch to HTTPS tunnel or VPN.');
  }

  const startedAt = Date.now();
  const client = new HttpMcpClient({
    baseUrl: options.baseUrl,
    bearerToken: options.bearerToken,
    fetchImpl: options.fetchImpl,
  });

  const info = await client.initialize();
  const latencyMs = Date.now() - startedAt;

  return {
    ok: true,
    origin: parsed.origin,
    isLoopback,
    usesHttps: parsed.protocol === 'https:',
    protocolVersion: info?.protocolVersion ?? 'unknown',
    serverName: info?.serverInfo?.name ?? 'unknown',
    serverVersion: info?.serverInfo?.version ?? 'unknown',
    latencyMs,
    warnings,
  };
}
