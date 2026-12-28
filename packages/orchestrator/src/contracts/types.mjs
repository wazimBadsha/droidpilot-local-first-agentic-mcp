// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import crypto from 'node:crypto';

export const RiskTier = Object.freeze({
  READ_ONLY: 'READ_ONLY',
  DRAFT: 'DRAFT',
  STATE_CHANGE: 'STATE_CHANGE',
  EXTERNAL_SEND: 'EXTERNAL_SEND',
  DESTRUCTIVE: 'DESTRUCTIVE',
  SENSITIVE_APP: 'SENSITIVE_APP',
});

export const RISK_ORDER = Object.freeze([
  RiskTier.READ_ONLY,
  RiskTier.DRAFT,
  RiskTier.STATE_CHANGE,
  RiskTier.EXTERNAL_SEND,
  RiskTier.DESTRUCTIVE,
  RiskTier.SENSITIVE_APP,
]);

export const ErrorCode = Object.freeze({
  AUTH_REQUIRED: 'DP_AUTH_REQUIRED',
  RATE_LIMITED: 'DP_RATE_LIMITED',
  POLICY_DENIED: 'DP_POLICY_DENIED',
  APPROVAL_REQUIRED: 'DP_APPROVAL_REQUIRED',
  APPROVAL_TAMPERED: 'DP_APPROVAL_TAMPERED',
  APPROVAL_EXPIRED: 'DP_APPROVAL_EXPIRED',
  IDEMPOTENCY_CONFLICT: 'DP_IDEMPOTENCY_CONFLICT',
  STALE_UI: 'DP_STALE_UI',
  DEVICE_UNREACHABLE: 'DP_DEVICE_UNREACHABLE',
  CANCELLED: 'DP_CANCELLED',
});

export class DroidPilotError extends Error {
  /**
   * @param {string} code
   * @param {string} message
   * @param {object} [meta]
   */
  constructor(code, message, meta = {}) {
    super(message);
    this.name = 'DroidPilotError';
    this.code = code;
    this.meta = meta;
  }
}

/**
 * Deterministic canonical JSON serializer with recursively sorted keys.
 * @param {unknown} value
 * @returns {string}
 */
export function canonicalJson(value) {
  if (Array.isArray(value)) {
    return `[${value.map(canonicalJson).join(',')}]`;
  }
  if (value !== null && typeof value === 'object') {
    const keys = Object.keys(value).sort();
    return `{${keys.map((k) => `${JSON.stringify(k)}:${canonicalJson(value[k])}`).join(',')}}`;
  }
  return JSON.stringify(value);
}

/**
 * Computes the SHA-256 digest bound to a workflow step's exact execution payload.
 * @param {object} step
 * @returns {string}
 */
export function hashStepPayload(step) {
  const canonical = canonicalJson({
    stepId: step.id,
    tool: step.tool,
    targetApp: step.targetApp ?? null,
    deviceId: step.deviceId ?? null,
    args: step.args ?? {},
  });
  return crypto.createHash('sha256').update(canonical, 'utf8').digest('hex');
}

/**
 * Constant-time UTF-8 string comparison for digests and tokens.
 * @param {string} a
 * @param {string} b
 * @returns {boolean}
 */
export function constantTimeEqual(a, b) {
  if (typeof a !== 'string' || typeof b !== 'string') return false;
  const ba = Buffer.from(a, 'utf8');
  const bb = Buffer.from(b, 'utf8');
  if (ba.length !== bb.length) return false;
  return crypto.timingSafeEqual(ba, bb);
}
