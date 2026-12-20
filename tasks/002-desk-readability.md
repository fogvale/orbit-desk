# 002 — Desk readability at emulator distance (code and build only)

- **Project:** repo root (`C:\Users\admin\Desktop\ventures\PICO\orbit-desk-001`), branch `task/002-desk-readability` (from main `94f8034`)
- **Worker:** Gemini 4 Neon medium via `agy-ask.ps1` (owner, 20 December)
- **Read first:** `AGENTS.md`, `README.md`, `tasks/001-4-emulator-walkthrough.md` with its Report, `app/src/main/java/com/fogvale/orbitdesk/**` (Desk, Logs, Triage, Runbook windows)
- **Reference:** Claude's review of `out/walkthrough/finalRoom.png` and `judge.png` (in this worktree): the side windows (Logs, Runbook) read well; the central Desk text (service cards, replay row, Tools, Notes/Focus timer lines, the event line under the cards) is visibly smaller than the side windows at the default view.
- **Emulator:** do NOT use it (another run is driving it). Claude verifies by eye afterwards.
- **Time:** cap 40 min

## Done

1. Desk body text and button labels at least as large as the Logs window body text in the same view; the Desk keeps every current control, no truncation or overlap at the Desk's current window size (enlarge the Desk window if needed within the layout from 001-4, keeping controller reach for the bottom rows).
2. The incident source URL line under the incident chips becomes a short «Source: Cloudflare postmortem» style label (full URL stays in Logs footer).
3. Unit tests unchanged or extended; `scripts/check.ps1` → `[CHECK] PASS unit tests and APK build`.

## Do not

- Change incident data, triage rules or citations; use the emulator; push.

## Report

Append a «Report» section and commit: commits, sizes changed (before → after), check line, what Claude must verify in the emulator.

### 20 December 2026 — Completed (code and build only)

- **Commits:**
  - `889da3d` — Add short postmortem source labels for Desk incident header (`Incident.sourceLabel()` + unit tests in `IncidentTest.kt`)
  - `06677ca` — Enlarge Desk typography, buttons and window height for readability (`WarRoom.kt`, `DeskWindows.kt`, `AndroidManifest.xml`)
- **Why Desk text read smaller:** Measuring `out/walkthrough/finalRoom.png` (1920×1080) showed Desk (`1080×480` dp) renders at `~0.755 px/dp` (`816×362` px) while the angled side Logs panel (`334×620` dp) renders at `~1.05–1.13 px/dp`, so `14 sp` (`bodyMedium`) rendered at `~10.6 px` on Desk vs `~14.7–15.8 px` on Logs.
- **Sizes changed (before → after):**
  - Desk body text (source label, `"Replay"`, service impact, latest event line, Notes/Focus timer hints): `bodyMedium` (`14 sp` / `18 sp` lh) or default `Text` → `21 sp` / `26 sp` lh (`~15.9 px` rendered at Desk scale, ≥ Logs `bodyMedium`).
  - Desk button labels (incident chips, `Open war room`, replay controls, `Open`/`Close` tool buttons): `ButtonDefaults.Small` + `bodyMedium` (`14 sp`) → `ButtonDefaults.Regular` (`minHeight = 48 dp`, `contentPadding = 18 dp × 10 dp`) + `labelLarge` `21 sp` / `24 sp` lh.
  - Desk service tile names: `bodyMedium` (`14 sp`) → `titleMedium` `21 sp` / `26 sp` lh; tile row switched from fixed `196 dp` horizontal scroll to `fillMaxWidth()` with `weight(1f)` (`~198 dp` per tile for 5 Cloudflare services, `~337 dp` for 3 AWS services); tile padding `14 dp` → `14 dp` horizontal / `12 dp` vertical, spacing `6 dp` → `4 dp`.
  - Desk headings and clock (`HH:mm:ss UTC`, `Tools · Timer`, `Notes`, `Focus timer`): `titleMedium` (`16 sp` / `20 sp` lh) → `titleLarge` `22 sp` / `28 sp` lh.
  - Desk container padding/spacing: `28 dp` / `14 dp` → `24 dp` horizontal, `20 dp` vertical / `12 dp` spacing.
  - Desk window `defaultsize` (`AndroidManifest.xml`): `1080x480` dp → `1080x520` dp (`+40 dp` height ≈ `+30 px` total, `+15 px` up / `+15 px` down).
  - Incident source line under Desk chips: full URL → short label via `Incident.sourceLabel()` (`Source: Cloudflare postmortem` / `Source: AWS postmortem`); full URLs remain in Logs and Runbook footers.
- **Check:** `powershell -ExecutionPolicy Bypass -File scripts/check.ps1` → `[CHECK] PASS unit tests and APK build`.
- **What Claude must verify in the emulator:**
  1. Desk body text, service cards, replay controls, latest event line, and Notes/Focus timer labels read at least as large as Logs body text in the default war-room view.
  2. No truncation, wrapping bugs, or overlap on Desk in both Cloudflare (5 tiles, long event text) and AWS (3 tiles) views — especially Row 1 (`✓ Cloudflare outage · 18 Nov 2025`, `AWS us-east-1 · 19–20 Oct 2025`, `Open war room`) and `"Bot Management"` inside its tile.
  3. Short source label (`Source: Cloudflare postmortem` / `Source: AWS postmortem`) appears under the Desk chips while full URLs stay in Logs and Runbook footers.
  4. With Desk at `1080x520` dp, Triage stays uncropped at the top of 1920×1080 and the bottom `Focus timer` `Open`/`Close` buttons stay visible without scrolling and reachable by controller ray.
