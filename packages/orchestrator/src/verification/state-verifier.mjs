// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import crypto from 'node:crypto';
import { RiskTier } from '../contracts/types.mjs';

/**
 * Computes a whitespace-normalized SHA-256 screen fingerprint for stale-UI detection.
 * @param {string} snapshotText
 * @returns {string}
 */
export function computeScreenFingerprint(snapshotText) {
  const normalized = String(snapshotText ?? '')
    .replace(/\r\n/g, '\n')
    .replace(/[ \t]+/g, ' ')
    .trim();
  return crypto.createHash('sha256').update(normalized, 'utf8').digest('hex').slice(0, 24);
}

/**
 * Evaluates postconditions after step execution.
 * Refuses to report VERIFIED unless concrete evidence confirms the expected outcome.
 * @param {{
 *   step: object,
 *   beforeFingerprint: string | null,
 *   afterFingerprint: string | null,
 *   afterScreenText: string | null,
 *   toolError: boolean,
 *   toolText: string,
 * }} input
 */
export function verifyPostcondition(input) {
  const { step, beforeFingerprint, afterFingerprint, afterScreenText, toolError, toolText } = input;

  if (toolError) {
    return {
      status: 'FAILED',
      staleDetected: false,
      evidence: `Device tool returned error: ${String(toolText ?? '').slice(0, 200)}`,
    };
  }

  const changed =
    beforeFingerprint !== null &&
    afterFingerprint !== null &&
    beforeFingerprint !== afterFingerprint;
  const expect = step.expect ?? {};

  if (expect.textIncludes) {
    const haystack = String(afterScreenText ?? toolText ?? '').toLowerCase();
    const needle = String(expect.textIncludes).toLowerCase();
    if (haystack.includes(needle)) {
      return {
        status: 'VERIFIED',
        staleDetected: false,
        evidence: `Postcondition verified expected marker '${expect.textIncludes}'.`,
      };
    }
    return {
      status: changed ? 'UNVERIFIED' : 'STALE_UI',
      staleDetected: !changed,
      evidence: changed
        ? `Screen changed, but expected marker '${expect.textIncludes}' was absent.`
        : `Screen fingerprint unchanged (${afterFingerprint}) and '${expect.textIncludes}' was absent.`,
    };
  }

  if (expect.screenMustChange || (step.riskTier !== RiskTier.READ_ONLY && expect.verifyScreen !== false)) {
    if (beforeFingerprint && afterFingerprint) {
      return changed
        ? {
            status: 'VERIFIED',
            staleDetected: false,
            evidence: `Screen fingerprint transitioned (${beforeFingerprint} -> ${afterFingerprint}).`,
          }
        : {
            status: 'STALE_UI',
            staleDetected: true,
            evidence: `Screen fingerprint unchanged (${afterFingerprint}); refusing to claim success.`,
          };
    }
    return {
      status: 'UNVERIFIED',
      staleDetected: false,
      evidence: 'Before/after screen fingerprints unavailable for mutation verification.',
    };
  }

  if (step.riskTier === RiskTier.READ_ONLY) {
    const length = String(toolText ?? '').trim().length;
    return {
      status: length > 0 ? 'VERIFIED' : 'UNVERIFIED',
      staleDetected: false,
      evidence: length > 0 ? `Read-only step returned ${String(toolText).length} chars.` : 'Read-only step returned empty output.',
    };
  }

  return {
    status: 'UNVERIFIED',
    staleDetected: false,
    evidence: 'Insufficient postcondition evidence to mark step VERIFIED.',
  };
}
