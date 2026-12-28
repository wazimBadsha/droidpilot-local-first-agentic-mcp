// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
(function () {
  // 1. Dark/Light theme switcher with persistence
  const root = document.documentElement;
  const saved = localStorage.getItem('dp-theme');
  if (saved === 'light' || saved === 'dark') root.setAttribute('data-theme', saved);

  const toggleBtn = document.querySelector('[data-theme-toggle]');
  const syncLabel = () => {
    if (!toggleBtn) return;
    const isDark = root.getAttribute('data-theme') !== 'light';
    toggleBtn.textContent = isDark ? 'Light theme' : 'Dark theme';
    toggleBtn.setAttribute('aria-pressed', String(!isDark));
  };
  syncLabel();
  toggleBtn?.addEventListener('click', () => {
    const next = root.getAttribute('data-theme') === 'light' ? 'dark' : 'light';
    root.setAttribute('data-theme', next);
    localStorage.setItem('dp-theme', next);
    syncLabel();
  });

  // 2. Mobile navigation drawer
  const menuBtn = document.querySelector('[data-menu-toggle]');
  const nav = document.querySelector('[data-primary-nav]');
  menuBtn?.addEventListener('click', () => {
    const open = nav?.classList.toggle('open');
    menuBtn.setAttribute('aria-expanded', String(Boolean(open)));
  });

  // 3. Copy-code buttons
  document.querySelectorAll('.copy-btn').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const code = btn.parentElement?.querySelector('code')?.textContent ?? '';
      try {
        await navigator.clipboard.writeText(code);
        btn.textContent = 'Copied';
        setTimeout(() => { btn.textContent = 'Copy'; }, 1400);
      } catch {
        btn.textContent = 'Select & copy';
      }
    });
  });

  // 4. Docs sidebar instant filter
  const searchInput = document.getElementById('docs-search');
  if (searchInput) {
    const tocItems = Array.from(document.querySelectorAll('.toc-list li'));
    const sections = Array.from(document.querySelectorAll('.doc-section'));
    searchInput.addEventListener('input', () => {
      const q = searchInput.value.trim().toLowerCase();
      tocItems.forEach((li) => {
        li.style.display = !q || li.textContent.toLowerCase().includes(q) ? '' : 'none';
      });
      sections.forEach((sec) => {
        sec.style.display = !q || sec.textContent.toLowerCase().includes(q) ? '' : 'none';
      });
    });
  }

  // 5. Interactive client-side Workflow Planner preview (deterministic demo logic)
  const form = document.getElementById('planner-preview-form');
  const input = document.getElementById('planner-preview-input');
  const output = document.getElementById('planner-preview-output');

  const badgeClass = (tier) => {
    if (tier === 'READ_ONLY') return 'badge-ro';
    if (tier === 'DESTRUCTIVE' || tier === 'SENSITIVE_APP') return 'badge-err';
    return 'badge-warn';
  };

  function classifyPreview(goalText) {
    const g = goalText.toLowerCase();
    if (/bank|upi|wallet|authenticator|password|bitwarden/.test(g)) {
      return [
        { tool: 'policy_guard', tier: 'SENSITIVE_APP', title: 'Blocked by sensitive-app denylist', meta: 'No screen read or tap permitted.' },
      ];
    }
    const steps = [];
    if (/whatsapp|slack|message|reply|draft|email|gmail/.test(g)) {
      steps.push(
        { tool: 'screen_snapshot', tier: 'READ_ONLY', title: 'Inspect active inbox / thread', meta: 'Untrusted-data boundary active · max 2 retries' },
        { tool: 'input_draft_text', tier: 'DRAFT', title: 'Insert draft reply (no send)', meta: 'Approval gate · SHA-256 payload bound' },
        { tool: 'gesture_tap', tier: 'EXTERNAL_SEND', title: 'Tap Send checkpoint', meta: 'Explicit human approval required · max 1 attempt' },
      );
    }
    if (/calendar|meeting|conflict|schedule/.test(g)) {
      steps.push(
        { tool: 'app_launch', tier: 'READ_ONLY', title: 'Open Calendar app', meta: 'com.google.android.calendar' },
        { tool: 'screen_snapshot', tier: 'READ_ONLY', title: 'Scan agenda for overlaps', meta: 'Read-only inspection' },
      );
    }
    if (/clean|delete|unsubscribe|spam/.test(g)) {
      steps.push(
        { tool: 'screen_snapshot', tier: 'READ_ONLY', title: 'List cleanup candidates', meta: 'Read-only scan' },
        { tool: 'gesture_tap', tier: 'DESTRUCTIVE', title: 'Delete / Unsubscribe batch', meta: 'Explicit human approval + screen fingerprint check' },
      );
    }
    if (steps.length === 0) {
      steps.push(
        { tool: 'screen_snapshot', tier: 'READ_ONLY', title: 'Capture current screen tree', meta: 'Default read-only starting step' },
        { tool: 'state_verifier', tier: 'READ_ONLY', title: 'Return framed summary', meta: 'No unverified mutations executed' },
      );
    }
    return steps;
  }

  function renderPlan(goalText) {
    if (!output) return;
    const steps = classifyPreview(goalText);
    output.innerHTML = '';
    steps.forEach((s, idx) => {
      const card = document.createElement('div');
      card.className = 'plan-step';
      const head = document.createElement('div');
      head.className = 'plan-step-head';
      const title = document.createElement('span');
      title.className = 'plan-step-title';
      title.textContent = `${idx + 1}. ${s.title}`;
      const badge = document.createElement('span');
      badge.className = `badge ${badgeClass(s.tier)}`;
      badge.textContent = s.tier.replace('_', ' ');
      const meta = document.createElement('span');
      meta.className = 'plan-step-meta';
      meta.textContent = `${s.tool} · ${s.meta}`;
      head.append(title, badge);
      card.append(head, meta);
      output.append(card);
    });
  }

  if (form && input && output) {
    renderPlan(input.value);
    form.addEventListener('submit', (e) => {
      e.preventDefault();
      if (input.value.trim()) renderPlan(input.value.trim());
    });
    document.querySelectorAll('[data-sample-goal]').forEach((chip) => {
      chip.addEventListener('click', () => {
        input.value = chip.getAttribute('data-sample-goal') ?? '';
        renderPlan(input.value);
      });
    });
  }
})();
