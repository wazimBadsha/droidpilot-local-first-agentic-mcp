# DroidPilot MCP — Design System ("Precision Instrument")

Single source of truth: [`brand/design-tokens.json`](../../brand/design-tokens.json), automatically compiled into:
- Web CSS variables: [`apps/web/src/tokens.css`](../../apps/web/src/tokens.css)
- Android Jetpack Compose tokens: [`android/app/src/main/kotlin/dev/badhusha/droidpilot/ui/theme/DesignTokens.kt`](../../android/app/src/main/kotlin/dev/badhusha/droidpilot/ui/theme/DesignTokens.kt)

Run `node packages/config-tools/generate-theme.mjs` after any token change.

## 1. Design Principles

1. **Instrument Clarity over Decoration** — Crisp 1px hairlines, disciplined spacing, zero gratuitous gradients or glass blur.
2. **Semantic Signal Color** — Every hue encodes system truth: connectivity, permission safety, approval pause, or verification proof.
3. **Calm Technical Confidence** — Feels like avionics or an engineering debugger built for humans, not a noisy consumer app.
4. **Honest Feedback** — Unverified or blocked states look unmistakable; never disguise uncertainty as green success.

## 2. Color Palette

### Dark Theme (Default)

| Token | Hex | Purpose |
| :--- | :--- | :--- |
| `canvas` | `#0B0F14` | Primary page/window backdrop |
| `surface` | `#111720` | Cards, panels, sheets |
| `surfaceElevated` | `#17202B` | Hover surfaces, active drawers, code blocks |
| `surfaceSunken` | `#080B0F` | Embedded terminals, inputs |
| `border` / `borderStrong` | `#222E3C` / `#314154` | Hairlines and focusable dividers |
| `textPrimary` / `textSecondary` / `textMuted` | `#EDF2F7` / `#9FB0C3` / `#708296` | Primary, supporting, and metadata text |
| `primary` / `primaryHover` / `onPrimary` | `#14B8A6` / `#2DD4BF` / `#042320` | Precision teal primary actions |
| `telemetry` / `telemetryContainer` | `#38BDF8` / `#0C293B` | `READ_ONLY` state & connectivity telemetry |
| `verified` / `verifiedContainer` | `#10B981` / `#0B2B20` | Postcondition-verified completion |
| `approval` / `approvalContainer` | `#F59E0B` / `#332208` | Human approval checkpoints & `DRAFT`/`EXTERNAL_SEND` |
| `blocked` / `blockedContainer` | `#EF4444` / `#351113` | `DENIED`, `BLOCKED`, `DESTRUCTIVE`, `STALE_UI` |

### Light Theme

| Token | Hex | Purpose |
| :--- | :--- | :--- |
| `canvas` | `#F5F7FA` | Warm-cool drafting paper canvas |
| `surface` / `surfaceElevated` | `#FFFFFF` / `#EEF2F6` | Elevated panels & subtle grouping |
| `border` / `borderStrong` | `#D4DCE6` / `#B2C0D0` | Crisp hairline borders |
| `textPrimary` / `textSecondary` / `textMuted` | `#0F172A` / `#435368` / `#627388` | High-contrast ink tones |
| `primary` / `telemetry` / `verified` / `approval` / `blocked` | `#0F766E` / `#0369A1` / `#047857` / `#B45309` / `#B91C1C` | AA-accessible semantic inks |

## 3. Typography Scale

- **UI Sans:** `Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif`
- **Technical Mono:** `'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, Consolas, monospace` (used for hashes, JSON-RPC, commands, package names, and audit logs, with `font-variant-numeric: tabular-nums`)

| Style | Size | Line Height | Weight | Tracking |
| :--- | ---: | ---: | ---: | ---: |
| Display | 48px | 1.08 | 700 | `-0.03em` |
| H1 | 32px | 1.18 | 700 | `-0.025em` |
| H2 | 24px | 1.25 | 650 | `-0.02em` |
| H3 | 18px | 1.35 | 600 | `-0.01em` |
| Body | 15px | 1.60 | 400 | `0em` |
| Small | 13px | 1.50 | 500 | `0em` |
| Micro (badges/labels) | 11px | 1.40 | 600 | `+0.06em` |

## 4. Spacing, Radii & Motion

- **Spacing scale:** `4 / 8 / 16 / 24 / 32 / 48 / 72 px`
- **Corner radii:** `sm 6px` (badges, inputs), `md 10px` (buttons, code blocks), `lg 14px` (cards, panels), `pill 999px` (status dots/chips)
- **Motion:** Subtle `140ms–200ms cubic-bezier(0.2, 0, 0, 1)` transitions on theme toggle, drawer expansion, and focus rings; respects `prefers-reduced-motion: reduce`.

## 5. Core Component Inventory

- **Logo Mark (`brand/droidpilot-mark.svg` / `ic_droidpilot_mark.xml`):** Precision chevron pilot reticle inside a framed dark square with compass ticks and emerald lock beacon.
- **Status Primitives:** `HealthDot` (connected / degraded / paused), `RiskBadge` (`READ_ONLY`, `DRAFT`, `STATE_CHANGE`, `EXTERNAL_SEND`, `DESTRUCTIVE`, `SENSITIVE_APP`), `MetricTile`, `ActionBanner`.
- **Approval Sheet:** Amber-bordered card displaying action summary, target app, risk tier, short SHA-256 payload digest (expandable full hash + canonical args), expiry countdown, and explicit Approve / Deny actions.
- **Interactive Command Preview (Web):** Live client-side planner decomposing natural-language input into risk-tagged steps with approval toggle inspection.
- **Code Block & Docs Search:** Monospace frame with one-click Copy button and instant client-side section filtering.
