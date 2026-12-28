// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.

/**
 * Multi-device registry with credential-free summaries and per-device policy overrides.
 */
export class DeviceRegistry {
  constructor() {
    /** @type {Map<string, { id: string, label: string, endpoint: string, tokenEnvVar: string | null, policyOverrides: object, registeredAt: string }>} */
    this.devices = new Map();
  }

  /**
   * Registers or updates a target Android device without persisting secret tokens directly.
   * @param {{ id: string, label: string, endpoint: string, tokenEnvVar?: string | null, policyOverrides?: object }} spec
   */
  register(spec) {
    if (!spec?.id || !/^[a-zA-Z0-9._-]+$/.test(spec.id)) {
      throw new Error('Device id must match /^[a-zA-Z0-9._-]+$/.');
    }
    const parsed = new URL(spec.endpoint);
    if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') {
      throw new Error(`Unsupported device endpoint protocol: ${parsed.protocol}`);
    }
    const entry = {
      id: spec.id,
      label: String(spec.label || spec.id),
      endpoint: parsed.toString().replace(/\/+$/, ''),
      tokenEnvVar: spec.tokenEnvVar ?? null,
      policyOverrides: { ...(spec.policyOverrides ?? {}) },
      registeredAt: new Date().toISOString(),
    };
    this.devices.set(entry.id, entry);
    return this.#sanitize(entry);
  }

  /** @param {string} id */
  get(id) {
    const found = this.devices.get(id);
    return found ? this.#sanitize(found) : null;
  }

  /** @param {string} id */
  resolvePolicy(id) {
    return { ...(this.devices.get(id)?.policyOverrides ?? {}) };
  }

  /** Returns credential-free metadata for all registered devices. */
  list() {
    return Array.from(this.devices.values()).map((d) => this.#sanitize(d));
  }

  /** @param {string} id */
  remove(id) {
    return this.devices.delete(id);
  }

  #sanitize(entry) {
    return {
      id: entry.id,
      label: entry.label,
      origin: new URL(entry.endpoint).origin,
      usesHttps: entry.endpoint.startsWith('https://'),
      tokenEnvVar: entry.tokenEnvVar,
      policyOverrides: { ...entry.policyOverrides },
      registeredAt: entry.registeredAt,
    };
  }
}
