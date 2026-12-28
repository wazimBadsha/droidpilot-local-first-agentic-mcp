// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import { hashStepPayload } from '../contracts/types.mjs';

const DEFAULT_LEDGER_TTL_MS = 24 * 60 * 60 * 1000;

/**
 * Caller-scoped idempotency ledger preventing duplicate side effects across retries.
 * Scoped strictly by `(callerId, deviceId, stepId)` and rejects payload drift.
 */
export class IdempotencyLedger {
  /** @param {{ ttlMs?: number, now?: () => number }} [options] */
  constructor(options = {}) {
    this.ttlMs = options.ttlMs ?? DEFAULT_LEDGER_TTL_MS;
    this.now = options.now ?? (() => Date.now());
    /** @type {Map<string, { payloadHash: string, outcome: object, recordedAt: number }>} */
    this.entries = new Map();
  }

  /**
   * @param {string} callerId
   * @param {object} step
   */
  check(callerId, step) {
    this.#prune();
    const key = this.#key(callerId, step);
    const existing = this.entries.get(key);
    if (!existing) return { hit: false, payloadConflict: false, outcome: null };
    const hash = hashStepPayload(step);
    if (existing.payloadHash !== hash) {
      return { hit: true, payloadConflict: true, outcome: null };
    }
    return { hit: true, payloadConflict: false, outcome: existing.outcome };
  }

  /**
   * @param {string} callerId
   * @param {object} step
   * @param {object} outcome
   */
  record(callerId, step, outcome) {
    this.#prune();
    this.entries.set(this.#key(callerId, step), {
      payloadHash: hashStepPayload(step),
      outcome,
      recordedAt: this.now(),
    });
  }

  #key(callerId, step) {
    return `${callerId}::${step.deviceId ?? 'default'}::${step.id}`;
  }

  #prune() {
    const now = this.now();
    for (const [k, v] of this.entries.entries()) {
      if (now - v.recordedAt >= this.ttlMs) this.entries.delete(k);
    }
  }
}
