# 001-4 — OrbitDesk Incident War Room: README walkthrough in the emulator

- **Project:** repo root
- **Branch:** `task/001-incident-war-room` (continue on it)
- **Read first:** `AGENTS.md`, `README.md` (Run in the emulator, Emulator test steps), `tasks/001-incident-war-room.md`, `tasks/001-3-traceable-evidence.md` with their Reports, `../AGENTS.md` (Stage 1 is a pass/fail run in the official PICO OS 6 Emulator; Stage 2 scores innovation, spatial design, technical implementation, polish), `scripts/smoke-emulator.ps1`, the PICO skills under `.claude/skills` if present
- **Tools and sources:** Gradle with `JAVA_HOME=C:\Users\admin\.pico\primer-cli\jdk\jdk-21.0.13.1+2`; `pico-cli` (`emulator status|stop|start`, `app install|launch|stop`, `app logcat`, `capture screenshot --spatial --size 1920x1080`, any emulator input command it offers); adb. No web sources, no paid APIs, no sign-in.
- **Emulator access:** Claude starts the PICO OS 6 emulator in the owner's own terminal (the rule in `../AGENTS.md`). You may run `adb`, `pico-cli app ...`, `pico-cli capture ...`, `pico-cli emulator status` and `pico-cli emulator input tap|drag --source controller|eye_hand` from your shell against that running emulator. Never run `pico-cli emulator start` or `stop`; if the emulator dies or its spatial runtime breaks, stop and report, and Claude restarts it.
- **Time:** about 90 minutes expected, cap 150 min (stop and report if exceeded)

## Goal

Runs 001 to 001-3 built the war room (Cloudflare 18 Nov 2025 and AWS us-east-1 Oct 2025 replays; Desk, Logs, Runbook and Triage windows placed around it; citations; checklist) and passed unit tests, but nothing was checked in the emulator: window placement, hover or focus feedback, readability at 1920×1080, replay timing and persistence are unverified. The branch merges only after this walkthrough passes.

After this run every README emulator test step has a pass or fail with a spatial screenshot, failures that are our code are fixed and re-verified, and the README states what the judge will see in the first 20 seconds.

## Done

1. Debug APK built from the branch head, installed and launched on the running PICO OS 6 emulator (already running; if it is not healthy, stop and report).
2. Each README emulator test step executed with emulator input (controller ray or hand input where the emulator offers it; adb intent or key only where it does not, stated per step); per step a spatial screenshot under `out/walkthrough/` and a pass or fail line in the Report.
3. Window placement: Logs left, Runbook right, Triage above the Desk, none overlapping or off-view at start; text readable at 1920×1080. Fix any that are not and re-shoot.
4. Persistence steps (note, timer, checklist across app restart) verified.
5. `scripts/check.ps1` passes (same result line as run 001-3).

## Sample first

- **The sample:** Done 1, the app launched with the Desk visible.
- **If it fails:** after one rebuild, stop and report the evidence.
- **The sample is checked before the rest:** no. Claude reviews the whole run after it ends.

## Accepted, do not change

- **Other:** incident data, sources and quotes accepted after run 001-3 (19 December 2026); Triage rules keyed to tags, services and order.

## Do

1. Commit fixes in small steps; screenshots stay in `out/`, not in git.

## Do not

- Change incident events, times or quotes.
- Uninstall, wipe, reinstall, start or stop the emulator; sign in, push or publish.

## Files

- modify: `app/**`, `README.md`, `tasks/001-4-emulator-walkthrough.md` (report only)

## Verify

- verify: `scripts/check.ps1` → the PASS line of run 001-3
- Media judgment needed: yes, after the run: Claude reviews the screenshots under `out/walkthrough/`.

## Report

20 December 2026 · PICO OS 6 emulator-5554 · branch 38affbf through 13437d6.
All filenames below are 1920×1080 spatial captures in `out/walkthrough/`. Controller taps unless indicated. ADB handled APK installation, in-place APK updates preserving data, process restarts and text entry. The emulator stayed running.

Initial launch passed (01.png). Initial placement failed (02b.png). Logs and Runbook extended past the sides and Triage was cropped above. Reduced the Desk height and panel dimensions, improved service contrast and focus visibility, and added panel Close controls. Ray limits required moving Runbook Close and timer controls inward (08reach.png, timerReach.png). Eye-hand input selected a Desk tile during the Close probe (07cf.png). Added a teal hover outline after the original effect proved faint. Rechecked the affected interactions below.

### Incident walkthrough

1. PASS — ADB launch intent. Both dated choices visible, Cloudflare running from 11:20 at ×60. Core proxy and Access change intensity (fresh.png, pulse1.png, pulse2.png).
2. PASS — Logs left, Runbook right, Triage above, all readable at full resolution without window overlap. Matching clocks and blue focus outline (judge.png, 08open.png). Controller drag ending over Workers KV produced teal hover without selection (finalRoom.png).
3. PASS — Paused and stepped back to 11:28. Blue selection, empty results, then matching E7 at 11:32 (03.png, 03kv.png).
4. PASS — Both Improving at 13:05. Rollback ranked first at 14:24. Controller drags through Logs exposed timeline entries, quotes, URL and E1 after E14. Rollback absent at 13:37 (04a.png, 04b.png, 04scroll.png, 04e1.png, 04back.png).
5. PASS — Cycled ×1, ×10, ×60. All clocks advanced from 15:34:16 to 15:52:36 in about 18 seconds. Automatic stop at 17:06 with all five Restored (05x1.png, 05x10.png, 05play.png, 05sync.png, 05end.png).
6. PASS — First action done, Access selected. AWS reset to paused 06:48, ×60, All services, empty checklist and matching A1/A2 citations (06access.png, 06.png).
7. PASS — DynamoDB mitigation, A4 ≈08:15 and 01:15 AM PDT. Only second AWS action checked. Cloudflare returned paused at 11:05 with first action checked (07.png, 07aws.png, 08reach.png).
8. PASS — Closed and reopened Runbook (08close.png, 08reopen.png). ADB force-stop and launch to ensure process death, then reopened and switched incidents. Only the respective first and second actions offered Undo (08cf.png, 08aws.png).

### Notes and Focus timer

1. PASS — Used the already running emulator per task. ADB install succeeded (01.png, tools1.png).
2. PASS — Controller selected the lower OrbitDesk library icon. Confirmed com.fogvale.orbitdesk in Android logs (library3.png, tools2desk.png).
3. PASS — Notes on right. Controller focused field, ADB input text entered Orbit42 since tap and drag lack text injection (keyboard2.png, tools3.png, toolsReady.png).
4. PASS — Timer left and Desk both read 24:57. After timer closure Desk reached 24:37 (tools4.png, tools4closed.png).
5. PASS — Closed Notes too, leaving Desk alone (tools5.png).
6. PASS — ADB force-stop and launch, then reopened Notes. Orbit42 persisted (tools6.png).
7. PASS — Same process restart with timer running. Desk went from 24:27 to 24:12 across roughly 16 seconds between capture files (tools5.png, tools7.png).

One overlapping Gradle run failed on intermediate files. Final standalone `scripts/check.ps1` returned `[CHECK] PASS unit tests and APK build`. Screenshots remain local for Claude's review.
