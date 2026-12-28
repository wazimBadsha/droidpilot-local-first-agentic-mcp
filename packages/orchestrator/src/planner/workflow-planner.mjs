// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
import crypto from 'node:crypto';
import { RiskTier } from '../contracts/types.mjs';

export const WORKFLOW_BLUEPRINTS = Object.freeze([
  {
    id: 'message-triage',
    title: 'Message Triage & Draft Replies',
    category: 'Communication',
    keywords: ['whatsapp', 'slack', 'teams', 'message', 'reply', 'draft', 'gmail', 'email', 'chat'],
    permissions: ['Accessibility Service', 'Screen read + draft input'],
    buildSteps: (goal) => {
      const app = detectTargetApp(goal) ?? 'com.whatsapp';
      return [
        {
          id: 'msg-read-thread',
          tool: 'screen_snapshot',
          targetApp: app,
          args: { includeScreenshot: false },
          riskTier: RiskTier.READ_ONLY,
          summary: 'Inspect visible inbox or conversation list without modifying state.',
          expect: { verifyScreen: false },
        },
        {
          id: 'msg-draft-reply',
          tool: 'input_draft_text',
          targetApp: app,
          args: { text: '<DRAFT_REPLY_TEXT>' },
          riskTier: RiskTier.DRAFT,
          summary: 'Draft reply text in compose field without pressing Send.',
          expect: { screenMustChange: true },
        },
        {
          id: 'msg-send-checkpoint',
          tool: 'gesture_tap',
          targetApp: app,
          args: { label: 'Send' },
          riskTier: RiskTier.EXTERNAL_SEND,
          summary: 'Send message checkpoint — requires explicit human approval.',
          expect: { screenMustChange: true },
        },
      ];
    },
  },
  {
    id: 'calendar-conflicts',
    title: 'Calendar Conflict Review',
    category: 'Productivity',
    keywords: ['calendar', 'schedule', 'meeting', 'conflict', 'agenda'],
    permissions: ['Accessibility Service'],
    buildSteps: () => [
      {
        id: 'cal-open-app',
        tool: 'app_launch',
        targetApp: 'com.google.android.calendar',
        args: { packageName: 'com.google.android.calendar' },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Launch Calendar app to view upcoming events.',
        expect: { verifyScreen: false },
      },
      {
        id: 'cal-read-agenda',
        tool: 'screen_snapshot',
        targetApp: 'com.google.android.calendar',
        args: { includeScreenshot: false },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Read today and upcoming schedule to spot overlaps (read-only).',
        expect: { verifyScreen: false },
      },
    ],
  },
  {
    id: 'cross-app-research',
    title: 'Cross-App Research & Comparison',
    category: 'Research',
    keywords: ['compare', 'price', 'hotel', 'flight', 'delivery', 'eta', 'research'],
    permissions: ['Accessibility Service'],
    buildSteps: () => [
      {
        id: 'res-capture',
        tool: 'screen_snapshot',
        targetApp: null,
        args: { includeScreenshot: false },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Read visible options, prices, and ETAs (read-only).',
        expect: { verifyScreen: false },
      },
      {
        id: 'res-scroll',
        tool: 'gesture_scroll',
        targetApp: null,
        args: { direction: 'down' },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Scroll to gather additional items for comparison.',
        expect: { verifyScreen: false },
      },
    ],
  },
  {
    id: 'form-prefill',
    title: 'Form Pre-Fill (Stop Before Submit)',
    category: 'Productivity',
    keywords: ['form', 'ticket', 'expense', 'booking', 'fill', 'submit'],
    permissions: ['Accessibility Service'],
    buildSteps: () => [
      {
        id: 'form-inspect',
        tool: 'screen_snapshot',
        targetApp: null,
        args: { includeScreenshot: false },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Inspect visible form fields and constraints (read-only).',
        expect: { verifyScreen: false },
      },
      {
        id: 'form-draft-field',
        tool: 'input_draft_text',
        targetApp: null,
        args: { text: '<FIELD_VALUE>' },
        riskTier: RiskTier.DRAFT,
        summary: 'Pre-fill form input without submitting.',
        expect: { screenMustChange: true },
      },
      {
        id: 'form-submit-checkpoint',
        tool: 'gesture_tap',
        targetApp: null,
        args: { label: 'Submit' },
        riskTier: RiskTier.EXTERNAL_SEND,
        summary: 'Submit form checkpoint — requires explicit human approval.',
        expect: { screenMustChange: true },
      },
    ],
  },
  {
    id: 'daily-briefing',
    title: 'Daily Personal Briefing',
    category: 'Productivity',
    keywords: ['briefing', 'daily', 'summary', 'prioritized', 'updates', 'morning'],
    permissions: ['Accessibility Service'],
    buildSteps: () => [
      {
        id: 'brief-snapshot',
        tool: 'screen_snapshot',
        targetApp: null,
        args: { includeScreenshot: false },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Read active screen updates to assemble prioritized action items.',
        expect: { verifyScreen: false },
      },
    ],
  },
  {
    id: 'ui-regression-qa',
    title: 'AI-Assisted Mobile UI QA',
    category: 'Developer',
    keywords: ['test', 'qa', 'bug', 'regression', 'layout', 'screenshot', 'verify'],
    permissions: ['Accessibility Service'],
    buildSteps: () => [
      {
        id: 'qa-snapshot',
        tool: 'screen_snapshot',
        targetApp: null,
        args: { includeScreenshot: true, annotate: true },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Capture semantic UI tree and annotated screenshot for regression checks.',
        expect: { verifyScreen: false },
      },
    ],
  },
  {
    id: 'settings-guide',
    title: 'Settings Inspector & Guidance',
    category: 'System',
    keywords: ['setting', 'wifi', 'bluetooth', 'battery', 'storage', 'permission'],
    permissions: ['Accessibility Service'],
    buildSteps: () => [
      {
        id: 'set-launch',
        tool: 'app_launch',
        targetApp: 'com.android.settings',
        args: { packageName: 'com.android.settings' },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Open Android Settings to inspect requested section.',
        expect: { verifyScreen: false },
      },
      {
        id: 'set-read',
        tool: 'screen_snapshot',
        targetApp: 'com.android.settings',
        args: { includeScreenshot: false },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Explain visible settings (modifications require separate approval).',
        expect: { verifyScreen: false },
      },
    ],
  },
  {
    id: 'safe-cleanup',
    title: 'Cleanup Review (Approve Before Delete)',
    category: 'Maintenance',
    keywords: ['clean', 'cleanup', 'unsubscribe', 'mute', 'delete', 'spam', 'newsletter'],
    permissions: ['Accessibility Service'],
    buildSteps: () => [
      {
        id: 'clean-scan',
        tool: 'screen_snapshot',
        targetApp: null,
        args: { includeScreenshot: false },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Scan visible items to propose cleanup candidates (read-only).',
        expect: { verifyScreen: false },
      },
      {
        id: 'clean-apply',
        tool: 'gesture_tap',
        targetApp: null,
        args: { label: 'Delete / Unsubscribe' },
        riskTier: RiskTier.DESTRUCTIVE,
        summary: 'Destructive cleanup checkpoint — requires explicit approval.',
        expect: { screenMustChange: true },
      },
    ],
  },
  {
    id: 'desktop-handoff',
    title: 'Desktop-to-Phone Continuity',
    category: 'Developer',
    keywords: ['open', 'continue', 'handoff', 'desktop', 'document', 'lookup'],
    permissions: ['Accessibility Service'],
    buildSteps: () => [
      {
        id: 'handoff-apps',
        tool: 'app_list',
        targetApp: null,
        args: {},
        riskTier: RiskTier.READ_ONLY,
        summary: 'Discover target app on connected Android device.',
        expect: { verifyScreen: false },
      },
      {
        id: 'handoff-read',
        tool: 'screen_snapshot',
        targetApp: null,
        args: { includeScreenshot: false },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Return structured screen state to the desktop agent.',
        expect: { verifyScreen: false },
      },
    ],
  },
  {
    id: 'knowledge-capture',
    title: 'Screen Reading & Accessibility Help',
    category: 'Accessibility',
    keywords: ['explain', 'accessibility', 'note', 'capture', 'extract', 'guide'],
    permissions: ['Accessibility Service'],
    buildSteps: () => [
      {
        id: 'cap-read',
        tool: 'screen_snapshot',
        targetApp: null,
        args: { includeScreenshot: false },
        riskTier: RiskTier.READ_ONLY,
        summary: 'Extract and summarize visible controls and text (read-only).',
        expect: { verifyScreen: false },
      },
    ],
  },
]);

function detectTargetApp(goal) {
  const lower = goal.toLowerCase();
  if (lower.includes('whatsapp')) return 'com.whatsapp';
  if (lower.includes('gmail') || lower.includes('email')) return 'com.google.android.gm';
  if (lower.includes('slack')) return 'com.Slack';
  if (lower.includes('teams')) return 'com.microsoft.teams';
  return null;
}

/** Lists workflow blueprint metadata without exposing runtime state. */
export function listWorkflowBlueprints() {
  return WORKFLOW_BLUEPRINTS.map(({ id, title, category, permissions }) => ({
    id,
    title,
    category,
    permissions,
  }));
}

/**
 * Decomposes a natural-language task into an inspectable, read-only-first workflow plan.
 * @param {string} goal
 * @param {{ deviceId?: string | null }} [options]
 */
export function decomposeGoal(goal, options = {}) {
  const text = String(goal ?? '').trim();
  if (!text) {
    throw new Error('Workflow goal must be a non-empty string.');
  }
  const lower = text.toLowerCase();
  const matched = WORKFLOW_BLUEPRINTS.filter((bp) => bp.keywords.some((kw) => lower.includes(kw)));
  const selected = matched.length > 0 ? matched : [WORKFLOW_BLUEPRINTS[WORKFLOW_BLUEPRINTS.length - 1]];

  const steps = [];
  const seenIds = new Set();
  const permissions = new Set();
  const deviceId = options.deviceId ?? null;

  for (const bp of selected) {
    for (const p of bp.permissions) permissions.add(p);
    for (const step of bp.buildSteps(text)) {
      if (!seenIds.has(step.id)) {
        seenIds.add(step.id);
        steps.push({ ...step, deviceId, workflow: bp.id });
      }
    }
  }

  return {
    planId: crypto.randomUUID(),
    deviceId,
    goal: text,
    matchedWorkflows: selected.map((b) => ({ id: b.id, title: b.title })),
    requiredPermissions: Array.from(permissions),
    readOnlyDefault: true,
    steps,
    approvalCheckpoints: steps
      .filter((s) => s.riskTier !== RiskTier.READ_ONLY)
      .map((s) => ({ stepId: s.id, riskTier: s.riskTier, summary: s.summary })),
  };
}
