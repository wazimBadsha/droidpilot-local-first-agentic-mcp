# DroidPilot MCP — UX Specification & Information Architecture

## 1. Product Promise

> "My AI agent can securely understand my request, interact with my Android device, complete approved workflows, verify results, and report what happened."

## 2. Target Personas

| Persona | Primary Goal | Anxiety / Friction | Design Response |
| :--- | :--- | :--- | :--- |
| **Amina — AI Platform Engineer** | Wire an Android device into Claude, Gemini, ChatGPT, or a local coding agent over MCP in under 5 minutes. | Broken OAuth configs, leaked tokens, unclear tool risks, opaque agent loops. | Copy-ready client snippets, live endpoint diagnostics, schema-driven tool discovery, redacted JSONL audit trail. |
| **Rohan — Everyday Power User** | Delegate phone chores (triage drafts, compare prices, check calendar conflicts, pre-fill forms) without babysitting taps. | Accidental sends, purchases, banking access, silent failures. | Task-first Command screen, human-readable plan preview, amber payload-bound approval card, emerald postcondition proof. |

## 3. Information Architecture (5 Task-Oriented Destinations)

Replacing low-level tool/settings sprawl with five clear destinations shared across Android Compose and Web Documentation:

1. **Command Center** — Health pulse (device link, accessibility readiness, privacy shield, active policy mode), active workflow progress, recent verified outcomes, and one-tap task launchers.
2. **Command (Natural Language)** — Conversational task input, context-aware starter prompts, instant structured plan preview (`READ_ONLY` vs `DRAFT` vs `EXTERNAL_SEND`), step-by-step execution tracker, inline approval checkpoint card, and evidence-backed completion summary.
3. **Workflows** — Active runs with instant Cancel, Pending Approvals queue with SHA-256 payload fingerprint verification, Execution History, Failed/Stale-UI inspector with bounded retry controls, and redacted Audit Timeline.
4. **Security Center** — Least-privilege tool toggles (high-blast tools off by default), sensitive-app denylist policies (banking, authenticators, self-control plane), connected AI client sessions, Bearer rotation status, and redacted audit viewer.
5. **Developer Hub** — MCP Streamable HTTP endpoint settings, client integration guides (ChatGPT, Claude, Gemini, Kimi, CLI/Cursor), live tool catalog discovery, health diagnostics, and Product Identity / Apache-2.0 About screen.

## 4. Primary User Journeys

```mermaid
flowchart LR
    Goal["Enter NL Goal"] --> Plan["Plan Decomposition\n(read-only first)"]
    Plan --> Policy{"Policy Engine\nCheck"}
    Policy -->|Blocked| Deny["BLOCKED Card\n(crimson, explains rule)"]
    Policy -->|Read-Only| Exec["Execute via MCP\n(max 2 retries)"]
    Policy -->|Consequential| Approve["Approval Card\n(amber, SHA-256 digest)"]
    Approve -->|Approved| ExecOnce["Execute Once\n(max 1 attempt, idempotent)"]
    Approve -->|Denied/Expired| Stop["Stopped Cleanly"]
    Exec --> Verify["Verify Postcondition\n(screen fingerprint)"]
    ExecOnce --> Verify
    Verify -->|Changed/Matched| Ok["VERIFIED Report\n(emerald evidence)"]
    Verify -->|Unchanged| Stale["STALE_UI Halted\n(never false success)"]
```

## 5. Cognitive-Load Reduction Strategy

- **Hide raw MCP plumbing by default:** End users see *"Read inbox (read-only)"* and *"Draft reply (waits for approval)"*; JSON-RPC payloads, tool IDs, and SHA-256 hashes sit inside expandable inspection drawers.
- **One primary action per screen:** Command Center → *Start a task*; Command → *Generate plan*; Approval Sheet → *Approve exact step*; Security Center → *Review flagged permissions*; Developer Hub → *Copy MCP config*.
- **State before chrome:** Color carries semantic meaning only (`teal` = active/action, `sky` = read-only/telemetry, `emerald` = verified proof, `amber` = human approval gate, `crimson` = blocked/error).

## 6. Accessibility Plan (WCAG 2.2 AA)

- Minimum **4.5:1** contrast for body text and **3:1** for large text/UI borders in both Dark and Light themes.
- Touch targets >= **48x48 dp** on Android and >= **40px** height on web interactive controls.
- Full keyboard navigation, visible `:focus-visible` outlines (`2px solid var(--dp-primary)`), `aria-live="polite"` status announcements on planner updates, and skip-to-content links.
- Color is never the sole indicator: every risk tier badge pairs color with uppercase text label and shape/icon.
- Android approval and secret views apply `FLAG_SECURE` and `accessibilityDataSensitive` guidance so automated UI readers cannot exfiltrate credentials or self-approve checkpoints.

## 7. Responsive Behavior

| Breakpoint | Layout | Navigation Pattern |
| :--- | :--- | :--- |
| `< 640px` (Phone) | Single-column stack, full-width primary CTAs | Android bottom NavigationBar (5 destinations); Web compact top bar + menu drawer |
| `640px – 1024px` (Tablet) | 2-column grid, side-by-side plan + inspector | NavigationRail on Android; collapsible Docs sidebar on Web |
| `> 1024px` (Desktop) | Max-width `1200px` centered canvas, 3-column summary grids, sticky Docs TOC | Horizontal top nav + persistent left Docs sidebar |
