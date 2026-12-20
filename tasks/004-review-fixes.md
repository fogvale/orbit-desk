# 004 — Fix the window lifecycle, triage and state bugs from the judge review

- **Project:** repo root
- **Branch:** `task/004-review-fixes` (from `task/003-judge-review`)
- **Read first:** `AGENTS.md`, `README.md`, `tasks/003-judge-review-report.md` (all of it, especially section 2 and ranks 3 and 5), `app/src/main/**`, `app/src/test/**`
- **Tools and sources:** repo only; Gradle with `JAVA_HOME=C:\Users\admin\.pico\primer-cli\jdk\jdk-21.0.13.1+2`. No emulator (another run uses it; Claude checks on the emulator afterwards), no web.
- **Time:** cap 60 min (stop and report if exceeded)

## Goal

The review scored OrbitDesk 23/40 and listed ten code defects. After this run the hero Desk view is clean (no expired `Timer: 00:00`), Notes and Focus timer never open on top of Logs or Runbook, the Desk has a «Close war room» action, triage cites current evidence, and the replay runs one ticker however many windows are open.

## Done

1. Window lifecycle (review items 1, 9, rank 3): Notes and Focus timer move behind a compact «Tools» control and no longer share a placement with Logs or Runbook; Desk tracks which war-room panels are open and offers «Close war room»; Notes and Timer get `.focusOutline()`.
2. Focus timer (item 4): an expired countdown resets to idle (Desk shows no timer line when idle); clamp before the `Long→Int` conversion; unit tests for expiry across restart and a far-past or corrupt `endsAt`.
3. Triage (items 2, 3, 7): the dependency rule fires for Dashboard → Workers KV in the Cloudflare data (fix the rule or the data, citing the postmortem section in the commit); mitigation never cites a recovery older than a later relapse; with a service filter, cited evidence is either shown in Logs or marked as from another service. Unit tests for each with the real JSON.
4. Replay state (items 5, 6, 8, 10): one shared ticker and one pulse phase for all windows, `key(name)` on tiles, atomic incident switch with bounds-checked `toggle`, the same start state on launch and on switching back to Cloudflare.
5. Remove template leftovers and unused dependencies the review names; README names every agent and model used and matches the new controls.
6. `scripts/check.ps1` → `[CHECK] PASS unit tests and APK build`.

## Sample first

- **The sample:** Done 2 with its tests.
- **If it fails:** report which timer state cannot be reached in tests.
- **The sample is checked before the rest:** no. Claude reviews the whole run after it ends.

## Accepted, do not change

- **Look:** Desk readability from task 002. Compare with: `out/review-002/desk.png`
- **Other:** the two incident datasets' facts and citations (only the dependency link may be corrected with a source), the monotonic replay clock, window sizes from task 002, controller-reach placement of Runbook Close and timer controls.

## Do

1. Commit in small steps on the branch.

## Do not

- Build the dependency map, timeline scrubber, volumetric or passthrough view, or restyle colours (review ranks 1, 2, 4 are separate decisions); use the emulator; push or publish.

## Files

- modify: `app/src/main/**`, `app/src/test/**`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `README.md`, `tasks/004-review-fixes.md` (report only)

## Verify

- verify: `scripts/check.ps1` → `[CHECK] PASS unit tests and APK build`
- Media judgment needed: yes, after the run: Claude installs the APK on the emulator and checks the Desk and the war room.

## Report

### 20 December 2026 — Completed

- **Commits (`task/004-review-fixes`):**
  - `47e9038` — Reset expired or corrupt FocusTimer to idle and clamp before Int cast (`FocusTimer.kt`, `FocusTimerTest.kt`)
  - `f54a411` — Fix Triage dependency, relapse and cross-service evidence rules (`TriageRules.kt`, `Incident.kt`, `WarRoom.kt`, `TriageRulesTest.kt`, `EvidenceTest.kt`)
  - `624ed2e` — Consolidate replay ticker, pulse phase, tile keys and atomic switch (`WarRoom.kt`)
  - `c8bbf90` — Move Tools behind drawer, avoid panel overlap, add Close war room and focus outlines (`Main.kt`, `DeskWindows.kt`, `WarRoom.kt`)
  - `9bc08e7` — Remove template leftovers, unused SDK dependencies and update README (`app/build.gradle.kts`, `gradle/libs.versions.toml`, `strings.xml`, `README.md`, removed `box.usdz`, `sci_fi_box.xml`, `ExampleUnitTest.kt`, `ExampleInstrumentedTest.kt`)
- **Summary of changes:**
  1. **Window lifecycle (items 1, 9, rank 3):** Collapsed Notes and Focus timer behind a compact **Tools** / **Hide tools** toggle on Desk; moved Notes and Timer placement below Desk (`Placement.bottom(desk)` and side-by-side `Placement.left`/`Placement.right` of each other) so they never overlap Logs or Runbook; tracked open war-room panels via `DisposableEffect` on `IncidentPanel` and added **Close war room** on Desk; added `.focusOutline()` to `NotesPage` and `TimerPage`.
  2. **Focus timer (item 4):** Clamped `remainingSeconds()` before `Long → Int` conversion without overflow; added `isIdle` and `reconcile(nowMillis)` so expired, zero-paused, or out-of-range `endsAt` timers reset to idle on restore and at runtime; hid the Desk timer line while idle; added unit tests for expiry across restart and far-past/corrupt `endsAt`.
  3. **Triage (items 2, 3, 7):** Updated `TriageRules.kt` so the dependency rule matches `Dashboard (E5, 11:30, Other impact during the incident) → Workers KV (E7, 11:32, Timeline · 11:32–13:05)` when the upstream's own dependency (`Core proxy`, `E2`/`E4`) was already failing and downstream had not recovered, without altering incident JSON facts; prevented `mitigation` from citing any recovery older than a later relapse on the same service; added `Replay.evidenceLabels()` so filtered Triage labels cross-service evidence IDs with their service name (e.g., `E4 (Core proxy), E7`); added unit tests for all three with real Cloudflare and AWS JSON.
  4. **Replay state (items 5, 6, 8, 10):** Replaced per-window ticker and per-tile pulse coroutines with one ref-counted ticker job and one shared pulse job in `Room` (syncing `anchor` on auto-stop); added `key(name)` on `ServiceTile`; bundled `replay` and `done` into atomic `RoomState` with bounds-checked `toggle(index)`; unified Cloudflare's start state (`11:20 UTC`, playing at ×60) on launch and when switching back from AWS.
  5. **Cleanup & README:** Removed `box.usdz`, `sci_fi_box.xml`, unused `hello` string, `ExampleUnitTest.kt`, `ExampleInstrumentedTest.kt`, and unused `spatial-ui-sense` / `spatial-ui-tracking` dependencies; updated `README.md` to match the new controls, drop the untraceable `13:04` remark, and list all AI agents and models used (Claude Code / Claude Opus 5.5, OpenAI Codex / GPT-6 / GPT-6.3-Astra medium, Google Antigravity / Gemini 4 Neon medium).
- **Verify:** `powershell -ExecutionPolicy Bypass -File scripts/check.ps1` → `[CHECK] PASS unit tests and APK build`
- **What Claude must verify on the emulator:**
  1. Hero Desk opens clean (no `Timer: 00:00`, compact **Tools** button, preserved task-002 readability).
  2. **Open war room** opens Logs, Runbook, and Triage; Desk switches to **Close war room** (or shows both when a subset is open) and **Close war room** closes all open war-room panels.
  3. Expanding **Tools** and opening Notes / Focus timer places them below Desk without overlapping Logs or Runbook; both show the blue focus outline when focused; an active timer shows `Timer: mm:ss` beside **Tools** and disappears once idle/expired.
  4. Selecting **Workers KV** at 11:32 shows `E4 (Core proxy), E7` in Triage; selecting **Dashboard** at 11:32 shows the `Workers KV → Dashboard` dependency hypothesis; switching AWS → Cloudflare returns to active `11:20 UTC` playback at ×60.

