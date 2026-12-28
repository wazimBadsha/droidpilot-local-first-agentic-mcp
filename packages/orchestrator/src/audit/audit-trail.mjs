// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import fs from 'node:fs';
import path from 'node:path';

const REDACTION_RULES = Object.freeze([
  { re: /Bearer\s+[A-Za-z0-9._~+/-]+=*/gi, replacement: 'Bearer <REDACTED_TOKEN>' },
  { re: /\beyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\b/g, replacement: '<REDACTED_JWT>' },
  { re: /\b[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\b/gi, replacement: '<REDACTED_UUID>' },
  { re: /\b(?:sk|pk|ghp|gho|xoxb|xoxp|AIza)[A-Za-z0-9_-]{16,}\b/g, replacement: '<REDACTED_API_KEY>' },
  { re: /\b(otp|code|pin|passcode|verification)\s*[:=-]?\s*(\d{4,8})\b/gi, replacement: '$1: <REDACTED_OTP>' },
  { re: /\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b/g, replacement: '<REDACTED_EMAIL>' },
  { re: /(?<!\w)(?:\+\d{1,3}[\s.-]?)?(?:\(\d{2,4}\)[\s.-]?)?\d{3,4}[\s.-]\d{3,4}(?:[\s.-]\d{2,4})?(?!\w)/g, replacement: '<REDACTED_PHONE>' },
]);

const SENSITIVE_FIELD_RE = /^(authorization|bearer|token|secret|password|passwd|otp|pin|api[-_]?key|cookie|tunnelurl)$/i;

/**
 * Redacts credentials, tokens, OTPs, emails, and phone numbers from arbitrary text.
 * @param {string} input
 * @returns {string}
 */
export function redactText(input) {
  let out = String(input ?? '');
  for (const { re, replacement } of REDACTION_RULES) {
    out = out.replace(re, replacement);
  }
  return out;
}

/**
 * Recursively redacts sensitive object keys and string values.
 * @param {unknown} value
 * @returns {unknown}
 */
export function redactValue(value) {
  if (typeof value === 'string') return redactText(value);
  if (Array.isArray(value)) return value.map(redactValue);
  if (value !== null && typeof value === 'object') {
    const out = {};
    for (const [k, v] of Object.entries(value)) {
      out[k] = SENSITIVE_FIELD_RE.test(k) ? '<REDACTED>' : redactValue(v);
    }
    return out;
  }
  return value;
}

/**
 * Append-only, redacted structured audit trail (in-memory + optional JSONL sink).
 */
export class AuditTrail {
  /** @param {{ filePath?: string | null, now?: () => string }} [options] */
  constructor(options = {}) {
    this.filePath = options.filePath ?? null;
    this.now = options.now ?? (() => new Date().toISOString());
    /** @type {object[]} */
    this.events = [];
  }

  /**
   * @param {string} event
   * @param {object} [details]
   */
  record(event, details = {}) {
    const entry = {
      timestamp: this.now(),
      event: String(event),
      details: redactValue(details),
    };
    this.events.push(entry);
    if (this.filePath) {
      fs.mkdirSync(path.dirname(this.filePath), { recursive: true });
      fs.appendFileSync(this.filePath, `${JSON.stringify(entry)}\n`, 'utf8');
    }
    return entry;
  }

  /** Returns a shallow clone of recorded events. */
  timeline() {
    return this.events.map((e) => ({ ...e }));
  }

  /**
   * Builds an evidence-backed, redacted workflow execution report.
   * @param {{ runId: string, goal: string, deviceId?: string | null, status: string, steps: object[] }} summary
   */
  buildReport(summary) {
    const counts = {
      VERIFIED: 0,
      UNVERIFIED: 0,
      STALE_UI: 0,
      AWAITING_APPROVAL: 0,
      BLOCKED: 0,
      FAILED: 0,
      CANCELLED: 0,
      DUPLICATE_SKIPPED: 0,
    };
    for (const step of summary.steps) {
      counts[step.status] = (counts[step.status] ?? 0) + 1;
    }
    return {
      runId: summary.runId,
      deviceId: summary.deviceId ?? null,
      goal: redactText(summary.goal),
      status: summary.status,
      counts,
      steps: summary.steps.map((s) => redactValue(s)),
      auditEvents: this.events.length,
      generatedAt: this.now(),
    };
  }
}
