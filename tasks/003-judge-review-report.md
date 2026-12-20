# 003 — Independent Judge Review of OrbitDesk Incident War Room

- **Reviewed commit:** `d740c05` (`task/003-judge-review` branched from `main`)
- **Perspective:** PICO Space Program Track A (Android/Kotlin, PICO Spatial SDK 6.3.4) independent judge
- **Inputs inspected:** `AGENTS.md`, `README.md`, `../AGENTS.md`, `../PLAN.md`, `tasks/001-*.md`, `tasks/002-desk-readability.md`, `out/walkthrough/*.png`, `out/review-002/desk.png`, `app/src/main/**`, `app/src/test/**`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `scripts/*`, `.github/workflows/build.yml`, `.githooks/pre-push`, `LICENSE`
- **Verification check:** `powershell -ExecutionPolicy Bypass -File scripts/check.ps1` → `[CHECK] PASS unit tests and APK build`

---

## 1. Judging Scorecard & Verdict

**Stage 1 (Emulator gate):** **PASS** (offline debug APK installs and launches cleanly on PICO OS 6 Emulator 6.3.1; verified in `tasks/001-4-emulator-walkthrough.md` with 53 captures and `out/review-002/desk.png`). *Caveat:* the full 4-window layout has not been re-captured after `d740c05` increased Desk height from `1080×480` to `1080×520` dp.

| Criterion (`../AGENTS.md`) | Score (1–10) | Strongest evidence | Main gap |
| --- | --- | --- | --- |
| **Innovation** *(passthrough, multi-window, hand and eye tracking)* | **5 / 10** | Four synchronized `WindowContainer` panels (`Desk`, `Logs`, `Runbook`, `Triage`) placed via `Placement.left/right/top` around a shared monotonic replay clock; two real public postmortems (Cloudflare Nov 2025, AWS us-east-1 Oct 2025) with deterministic rule-based triage. | **No passthrough, no 3D/volumetric view, no hand-gesture or eye-gaze interaction** (only standard pointer click/scroll and `spatialHoverEffect()`), and no in-app AI. Against Track A mixed-reality rivals (e.g., *Tabletale*'s tabletop object detection + AI GM), four flat 2D text panels with four `if`-rules read like a desktop web dashboard ported to floating windows rather than a spatial-first app. |
| **Spatial experience design** | **6 / 10** | Clean 4-panel surround layout fits 1920×1080 without overlap (`out/walkthrough/finalRoom.png`, `judge.png`); inward-placed controls for forward controller ray reach (`Runbook` Close on left, `Timer` buttons right-aligned); blue focus outline (`focusOutline()`); teal hover border; enlarged 21–22 sp Desk typography (`out/review-002/desk.png`). | Services are a flat 1D row of boxes with no visual dependency topology (`dependsOn` exists in JSON but is never drawn); ~40% of Desk is occupied by unrelated legacy `Notes` and `Focus timer` tools that **collide with `Logs` and `Runbook` on the exact same left/right slots**; Triage evidence IDs (`E4, E7`) are non-interactive text and leave ~60% empty grey space; post-`d740c05` 4-window framing is unverified. |
| **Technical implementation** *(emulator stability, AI coding agents, `@picoxr/pico-cli`)* | **7 / 10** | Clean pure-Kotlin domain model (`Incident.kt`, `TriageRules.kt`, `FocusTimer.kt`) with strict JSON/citation schema validation; single monotonic `SystemClock.elapsedRealtime()` anchor preventing multi-window speed multiplication; 57 unit tests passing; stable emulator walkthrough; clean `@picoxr/pico-cli` setup, scripts, and git history. | Multiple concrete defects: 4 duplicate ticker coroutines + 4× 25 fps pulse coroutines; dead `Dashboard → Workers KV` dependency metadata (`E5` at 11:30 precedes `E7` at 11:32); stale mitigation match after relapse; expired `FocusTimer` persists `00:00` across restarts (`desk.png`); `Long→Int` truncation bug in `FocusTimer.remainingSeconds()`; missing `key(name)` on service tiles; unused template assets and SDK deps (`box.usdz`, `spatial-ui-sense`, `spatial-ui-tracking`). |
| **Polish and presentation** | **5 / 10** | Honest, verifiable real-world outage data with section citations and short verbatim quotes; clear README with step-by-step emulator tests; no crashes or text clipping in walkthrough captures. | Utilitarian monochrome grey prototype look (identical dark-grey pill buttons with no active/inactive color distinction, unstyled plain-text log rows with no severity badges, no timeline scrubber bar); legacy `Tools · Timer: 00:00` clutters the hero Desk view (`out/review-002/desk.png`); `README.md` omits Gemini 4 Neon from the required AI agents list and has no demo video yet. |
| **Total** | **23 / 40** | | |

**Verdict:** OrbitDesk is a well-engineered, honest, emulator-stable prototype that clearly passes Stage 1, **but at 23/40 it would be passed over for a Track A main-track prize ($10k / $5k / $1k) today.** The core problem is not code hygiene—it is spatial ambition and presentation: a judge putting on a headset sees four plain grey 2D Compose panels floating in the default PICO room with a Pomodoro timer glued to the bottom of the Desk, zero 3D/passthrough/gaze/hand hooks, and non-interactive text lists. To compete for a Track A prize, OrbitDesk must turn its real incident data into something visibly spatial in the first 20 seconds (visual dependency topology + interactive Triage→Logs evidence linking + a genuine PICO OS 6 spatial hook), strip the colliding legacy tools out of the primary Desk layout, and upgrade its visual hierarchy from developer grey to a real war room.

---

## 2. Code Review of `app/src/main/**`

### Correctness Bugs & Input Edge Cases

1. **Window placement collision & missing lifecycle/open-state management (window open/close race)**
   - **Location:** `app/src/main/java/com/fogvale/orbitdesk/Main.kt:27-67`, `app/src/main/java/com/fogvale/orbitdesk/desk/DeskWindows.kt:94-117`, `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt:149-151, 226`
   - **Issue:** `Panel.Logs` and `TIMER_ID` both bind to `Placement.left(desk, offset = 24.dp)`; `Panel.Runbook` and `NOTES_ID` both bind to `Placement.right(desk, offset = 24.dp)`. Neither `DeskPage` nor `IncidentDesk` tracks open windows, closes colliding panels, or provides a **Close war room** button.
   - **Failure scenario:** A judge presses **Open war room** on Desk, then presses **Open** next to **Notes** or **Focus timer** (visible on the same screen). `Notes` spawns directly on top of `Runbook` and `Focus timer` spawns directly on top of `Logs`, occluding them. Worse, if the user closes the **Desk** window from the PICO OS caption bar (`AndroidManifest.xml:77`), `Logs`, `Runbook`, and `Triage` remain orphaned with no playback controls and no way to reopen Desk, and any subsequent `Placement` lookup (`containers.firstOrNull { it.id == DESK_ID }`) falls back to `Placement.none()`.

2. **Dead dependency rule in `cloudflare.json` + `TriageRules.kt` (`Dashboard → Workers KV` never fires)**
   - **Location:** `app/src/main/java/com/fogvale/orbitdesk/incident/TriageRules.kt:34-39`, `app/src/main/assets/incidents/cloudflare.json:74-108`
   - **Issue:** `TriageRules.rank()` requires `it.service == error.dependsOn && it.utc <= error.utc` (`TriageRules.kt:36`). In `cloudflare.json`, `E5` (`Dashboard`, `tags: ["error-spike", "dependency"]`, `dependsOn: "Workers KV"`) is at `11:30:00Z`, while `E7` (`Workers KV`, `error-spike`) is at `11:32:00Z`.
   - **Failure scenario:** Scrubbing or playing Cloudflare from `11:05` to `17:06`, selecting **Dashboard** never produces a dependency hypothesis linking it to `Workers KV`, even though `E5` explicitly declares that dependency in the incident data.

3. **Stale mitigation hypothesis after a service relapses**
   - **Location:** `app/src/main/java/com/fogvale/orbitdesk/incident/TriageRules.kt:25-33`
   - **Issue:** `mitigation` iterates `recoveries` newest-first and keeps the first match per service (`distinctBy { it.first }`). When a service recovers (`A10`), relapses (`A13`), and recovers again (`A16`) without a new mitigation between `A13` and `A16`, `A16` fails the rule and the loop falls back to the stale pre-relapse recovery `A10` (`A6, A9, A10`).
   - **Failure scenario:** In AWS us-east-1 at `17:36 UTC` (after EC2 relapsed at `13:21` `A13` and recovered at `17:36` `A16`), Triage cites `A6, A9, A10` from five hours earlier to claim *"Mitigation may explain the improvement in EC2"*, ignoring the intervening relapse `A13` and current recovery `A16`.

4. **Expired `FocusTimer` stays stuck at `00:00` across app restarts & `Long→Int` overflow in `remainingSeconds()`**
   - **Location:** `app/src/main/java/com/fogvale/orbitdesk/desk/FocusTimer.kt:15, 39-44`, `app/src/main/java/com/fogvale/orbitdesk/desk/DeskWindows.kt:93, 147-151`
   - **Issue:** (a) When a running timer reaches zero, `endsAtMillis` is never cleared or auto-reset in SharedPreferences, so `DeskPage` displays `Tools · Timer: 00:00` on every subsequent launch (visible in `out/review-002/desk.png`), and `Start` in `TimerPage` is disabled until the user opens Timer and presses `Reset`. (b) `((it - nowMillis + 999) / 1000).toInt().coerceIn(0, totalSeconds)` casts a `Long` difference to `Int` **before** clamping, and `decode()` accepts any `Long` for `endsAt`.
   - **Failure scenario:** (a) After any 25-minute countdown expires (even while closed), launching OrbitDesk days later greets the judge with `Tools · Timer: 00:00` on the main Desk. (b) If `endsAtMillis` is >24.8 days in the past (or corrupted to a large/small `Long`), `(it - nowMillis + 999) / 1000` wraps past `Int.MIN_VALUE` into a positive `Int`, displaying bogus remaining time instead of `00:00`.

5. **Redundant ticker coroutines across 4 windows + stale `anchor.playing` after auto-stop**
   - **Location:** `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt:49-76, 91-99`
   - **Issue:** `Room.observe()` launches a `while (replay.playing) { tick(); delay(250) }` coroutine inside **every** open window (`Desk`, `Logs`, `Runbook`, `Triage`). With all 4 panels open, `tick()` fires 4× per 250 ms (16×/s), recomposing all 4 windows 4× more often than intended. Additionally, when `tick()` reaches `end` (`17:06:00`), `replay.playing` becomes `false` but `anchor.playing` remains `true` until a user interaction calls `change()`.
   - **Failure scenario:** With all 4 panels open during playback, UI recomposition work quadruples unnecessarily (compounding emulator frame pacing); any future caller reading `anchor` directly or invoking `tick()` after auto-stop sees a stale `anchor.playing == true`.

6. **4× unthrottled 25 fps pulse coroutines + missing `key(name)` on `ServiceTile` (scenario switch mid-replay)**
   - **Location:** `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt:166-171, 182-194`
   - **Issue:** Each `Affected` service tile runs its own `LaunchedEffect(Unit)` loop every `40 ms` (25 fps × 4 tiles = 100 wakeups/s on Cloudflare, even when replay is **Paused**). Also `state.impacts.forEach` omits `key(name)`.
   - **Failure scenario:** Switching mid-replay from Cloudflare (5 tiles) to AWS (3 tiles) while hovering or pulsing slot 0 (`Bot Management`) reuses slot 0's `MutableInteractionSource` and hover state for `DynamoDB`.

7. **Cross-service Triage evidence missing from filtered Logs**
   - **Location:** `app/src/main/java/com/fogvale/orbitdesk/incident/Incident.kt:107, 129-132`, `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt:234-243, 260-266`
   - **Issue:** When a single service is selected (e.g., `Workers KV`), `Replay.hypotheses()` retains cross-service hypotheses that cite `Core proxy` (`E4`) + `Workers KV` (`E7`), while `Replay.logs` filters strictly to `Workers KV`.
   - **Failure scenario:** Judge selects `Workers KV` at `11:32`. Triage displays *"Evidence in Logs · E4, E7"*, but `E4` does not exist in the Logs panel; clicking `E4` does nothing.

8. **Non-atomic incident switch & unchecked `Room.toggle(index)`**
   - **Location:** `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt:57-61, 78-81`
   - **Issue:** `select()` updates `replay` inside `change { ... }` and then updates `done = loadDone(incident)` as a separate write; `toggle(index)` does not bounds-check `index in state.incident.runbook.indices`.
   - **Failure scenario:** Any Compose pass observing `replay` between the two writes sees the new incident paired with the old incident's `done` count/checkmarks.

9. **Inconsistent focus outlines on Notes and Focus timer**
   - **Location:** `app/src/main/java/com/fogvale/orbitdesk/desk/DeskWindows.kt:120, 135`
   - **Issue:** `DeskPage` and `IncidentPanel` apply `.focusOutline()`, but `NotesPage` and `TimerPage` do not.
   - **Failure scenario:** Clicking into `Notes` or `Focus timer` shows no blue focus outline, contradicting `README.md:46` (*"The focused panel has a blue outline."*).

10. **Inconsistent Cloudflare start state on launch vs. scenario switch**
    - **Location:** `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt:49, 59`
    - **Issue:** On launch, Cloudflare starts at `11:20:00 UTC` (`next().play()`, playing at ×60). Switching to AWS and back to Cloudflare calls `Replay(incident, speed = Speed.Minute)` (paused at `11:05:00 UTC`, all tiles `Unknown`).
    - **Failure scenario:** Documented in README step 7, so not a test failure, but feels jarring when a judge switches back to Cloudflare expecting the active outage and sees a blank `Unknown` board paused 15 minutes before the outage begins.

### Leftovers

- `app/src/main/assets/box.usdz` — unused 3D USDZ model from the PICO template (0 references).
- `app/src/main/res/drawable/sci_fi_box.xml` — unused template drawable (0 references).
- `app/src/main/res/values/strings.xml:3` — `<string name="hello">Hello, Spatial SDK!</string>` unused template string.
- `app/src/test/java/com/fogvale/orbitdesk/ExampleUnitTest.kt` and `app/src/androidTest/java/com/fogvale/orbitdesk/ExampleInstrumentedTest.kt` — untouched Android template placeholder tests (`2 + 2 == 4`).
- `app/build.gradle.kts:48-49` — `libs.spatial.ui.sense` and `libs.spatial.ui.tracking` declared as compile/runtime dependencies with zero imports in `app/src/main/**`.
- `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt:40` — SharedPreferences file still named `"cloudflare-2025"` despite storing multi-incident checklists (legacy compatibility comment present).

---

## 3. Claim Check (`README.md`)

| README.md claim (line) | Status | Trace / gap |
| --- | --- | --- |
| Kotlin + PICO Spatial SDK 6.3.4 (L3) | **Traced** | `app/build.gradle.kts:3`, `gradle/libs.versions.toml:5` (`spatialBom = "6.3.4"`). |
| Choose a public outage on Desk, replay offline, filter Logs, review Triage, follow Runbook checklist (L3) | **Traced** | `WarRoom.kt:41-43, 140-170, 234-266`; `Incident.kt:107, 129-132`. |
| Both incident files have 19 events, 4 follow-up actions, retrieved 19 Dec 2026 (L7) | **Traced** | `cloudflare.json` (`E1`–`E19`, 4 runbook, `2026-12-19`), `aws-us-east-1-2025-10.json` (`A1`–`A19`, 4 runbook, `2026-12-19`), `IncidentTest.kt:17-20`, `EvidenceTest.kt`. |
| Cloudflare 11:20 network failures vs 11:28 HTTP errors, 13:05 bypass, remediation checklist (L9) | **Traced** | `cloudflare.json` `E2`, `E4`, `E9`, `E10`, `runbookSection`. |
| *"The narrative also gives 13:04."* (L9) | **Untraceable** | No file in the repo (JSON, code, or `tasks/`) mentions `13:04` or archives the Cloudflare postmortem text. |
| AWS covers DynamoDB, EC2, NLB; picker uses local dates; Logs preserve PDT + section names; +7h = 20 Oct UTC (L10) | **Traced** | `aws-us-east-1-2025-10.json` (`title`, `services`, `utc`, `section` PDT strings). |
| AWS checklist *"follows the action items just before the closing section"* (L10) | **Partially untraceable** | `runbookSection` says `"Other AWS Services · closing action items"`, but the AWS page layout ("just before the closing section") is not archived in the repo. |
| Logs show paraphrase, section/timeline row, ≤2 quotes ≤25 words, source URL footer, minute precision, `≈` approx, simultaneous events together (L12) | **Traced** *(1 detail untraceable)* | `WarRoom.kt:215, 234-243, 272`; `Incident.kt:85-86, 106`. **Untraceable in repo:** *"including AWS milestones reported as reached by a given minute"* (external page wording not stored in repo). |
| Editorial annotations; Unknown = no impact report yet; E1 → Bot Management, E8 → Workers KV; closed 8-tag set; `dependsOn` (L14) | **Traced** | `Incident.kt:10-16, 81-82, 108-111`; `cloudflare.json` `E1`, `E8`. |
| Triage 4-tier rule order; visible evidence only; IDs link to Logs; no model/external service; checklist keyed by source URL on device (L16) | **Traced** *(caveat)* | `TriageRules.kt:17-46`, `Incident.kt:129-132, 141`, `WarRoom.kt:40, 79, 264`, no `INTERNET` permission in `AndroidManifest.xml`. *Caveat:* *"IDs link suggestions to Logs"* is textual only (not clickable). |
| Requirements: JDK 21, Android SDK 35, Node 20+, `@picoxr/pico-cli` (L20) | **Partially untraceable** | JDK 21 (`.github/workflows/build.yml:21`) and SDK 35 (`app/build.gradle.kts:9`) traced; **`Node 20+` is untraceable** in the repo (no `package.json`/`.nvmrc`). |
| Build commands, APK output path, CI triggers, `.githooks/pre-push` (L22–28) | **Traced** | `scripts/check.ps1`, `.github/workflows/build.yml:4-28`, `.githooks/pre-push:5-8`. |
| Emulator commands, `smoke-emulator.ps1`, `fix-emulator-version.ps1` 6.3.1→6.3.0 workaround (L32–40) | **Traced** | `app/build.gradle.kts:12`, `scripts/smoke-emulator.ps1`, `scripts/fix-emulator-version.ps1`. |
| First 20 seconds: 2 dated incidents, Cloudflare plays at 1 min/sec from 11:20, Core proxy & Access pulse red, Workers KV Affected at ~12 s (L44, L48) | **Traced** | `WarRoom.kt:49, 176, 182-191`, `cloudflare.json` (`E2`/`E3` 11:20, `E7` 11:32 → 12 min = 12 s at ×60). |
| *"Verified on the PICO OS 6 Emulator at 1920×1080."* (L46) | **Stale for HEAD (`d740c05`)** | Full walkthrough (`tasks/001-4-emulator-walkthrough.md`, `out/walkthrough/`) was run on `38affbf..13437d6` **before** `d740c05` enlarged Desk to `1080×520` dp. Only Desk alone (`out/review-002/desk.png`) was captured on `d740c05`. |
| *"The focused panel has a blue outline."* (L46) | **Partially false** | True for `Desk`, `Logs`, `Runbook`, `Triage` (`WarRoom.kt:86-89, 223`, `DeskWindows.kt:89`); **false for `Notes` and `Focus timer`** (`DeskWindows.kt:120, 135`). |
| Hover teal outline, selected blue border, steps 1–8 and Notes/Timer steps 1–7 (L46–66) | **Traced** | `WarRoom.kt:195-199`, `cloudflare.json`, `aws-us-east-1-2025-10.json`, `DeskWindows.kt`, `FocusTimer.kt`, `tasks/001-4-emulator-walkthrough.md`. |
| AI agents used: *"Claude Code (Claude Opus 5.5)"* and *"OpenAI Codex (GPT-6)"* (L68–72) | **Incomplete / untraceable** | **Omits Gemini 4 Neon medium**, which authored `002-desk-readability` shipped to `main` as `d740c05` (`tasks/002-desk-readability.md:4`, `../PLAN.md`)—violating the contest rule in `../AGENTS.md` (*"naming every AI coding agent and model used"*). Also `GPT-6` disagrees with `../PLAN.md` (`GPT-6.3-Astra medium`), and `Claude Opus 5.5` is not verified elsewhere in the repo. |
| License: Apache 2.0 (L74–76) | **Traced** | `LICENSE:1-2`. |

---

## 4. Verification Check

Ran `powershell -ExecutionPolicy Bypass -File scripts/check.ps1` in `C:\Users\admin\Desktop\ventures\PICO\orbit-desk-001`:

```text
[CHECK] PASS unit tests and APK build
```

---

## 5. Top Five Changes Ranked by Expected Judging Gain per Hour

| Rank | Change | Est. effort | Expected gain | Target files | Judge-visible acceptance test |
| --- | --- | --- | --- | --- | --- |
| **1** | **Interactive Service Dependency Map, Timeline Scrubber & Clickable Triage→Logs Evidence Links:** Replace the flat 1D service row on Desk with a Canvas/Compose directed dependency graph driven by `dependsOn` (animated propagation arrows on failing edges), add a clickable timeline scrubber bar with severity markers, and make Triage evidence chips (`E1`, `E14`, `A1`, `A2`) clickable to scroll/highlight the exact cited row in `Logs` (auto-widening the service filter if needed). | 3–4 h | **+4 to +5 pts** *(Spatial Design, Innovation, Polish)* | `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt`, `app/src/main/java/com/fogvale/orbitdesk/incident/Incident.kt`, `app/src/main/assets/incidents/cloudflare.json`, `app/src/test/java/com/fogvale/orbitdesk/incident/IncidentTest.kt` | Launch app, press **Open war room**: within 20 s Desk shows directed upstream→downstream arrows pulsing between failing services and an interactive timeline bar; tapping `E4` in Triage while `Workers KV` is selected switches/highlights `E4` in Logs immediately. |
| **2** | **Add a Real PICO OS 6 Spatial Hook (Volumetric 3D Topology or Passthrough + Eye-Hand Interaction):** Use `Form.Volumetric` (or passthrough + eye-gaze / hand-pinch via the already-linked `spatial-ui-sense` / `spatial-ui-tracking` APIs) to give the war room a genuine spatial centerpiece—e.g., a floating 3D service-blast-radius cluster above/in front of Desk or pinch-to-scrub timeline over passthrough—instead of four flat 2D panels in the default room. | 4–6 h | **+4 to +5 pts** *(Innovation, Spatial Design)* | `app/src/main/java/com/fogvale/orbitdesk/Main.kt`, `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt`, `app/src/main/AndroidManifest.xml`, `app/build.gradle.kts` | 1920×1080 emulator spatial capture shows the volumetric 3D status cluster (or passthrough war room) responding to eye-hand input and syncing live with Desk playback without cropping or frame-rate collapse. |
| **3** | **Demote Legacy Notes/Timer from Primary Desk & Fix Window Lifecycle/Collisions:** Collapse `Notes` and `Focus timer` behind a compact **Tools** toggle (or move their `Placement` to `Placement.bottom(desk)` / auto-close colliding panels), add a **Close war room** button with open-state tracking on Desk, add `.focusOutline()` to `NotesPage`/`TimerPage`, and auto-reset or clearly label expired `FocusTimer` state so Desk never greets judges with `Timer: 00:00`. | 1.5–2 h | **+2 to +3 pts** *(Spatial Design, Polish)* | `app/src/main/java/com/fogvale/orbitdesk/desk/DeskWindows.kt`, `app/src/main/java/com/fogvale/orbitdesk/desk/FocusTimer.kt`, `app/src/main/java/com/fogvale/orbitdesk/Main.kt`, `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt`, `app/src/test/java/com/fogvale/orbitdesk/desk/FocusTimerTest.kt` | After an expired timer and app restart, Desk opens clean with war-room controls only (no `Timer: 00:00` clutter); opening Notes/Timer while the war room is open never overlaps Logs/Runbook; **Close war room** closes all 3 panels; every window shows a blue focus outline when focused. |
| **4** | **War-Room Visual Hierarchy & Full 4-Window Emulator Re-Verification:** Replace monochrome grey pills and unstyled log text with high-contrast war-room styling—distinct accent states for active incident / `Play` / selected filter, color-coded severity badges (`Error` red, `Warning` amber, `Recovery` green, `Info` slate) in Logs, rule-tier badges (`Rollback`, `Mitigation`, `Dependency`, `Timing`) in Triage—and re-capture the full 4-window walkthrough on HEAD (`1080×520` dp Desk). | 2–3 h | **+2 to +3 pts** *(Polish, Spatial Design)* | `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt`, `app/src/main/res/values/themes.xml`, `app/src/main/res/values/colors.xml`, `README.md` | 1920×1080 spatial capture of all 4 windows open on HEAD confirms zero top/side clipping at `1080×520` dp, unmistakable active vs. inactive controls, color-coded severity badges in Logs, and tier chips in Triage. |
| **5** | **Fix Core State/Triage Bugs, Remove Template Leftovers & Fix README Contest Compliance:** Consolidate `Room` into one ticker coroutine + one shared pulse phase + `key(name)` on tiles; guard `FocusTimer.remainingSeconds()` against `Long→Int` wrap; fix `TriageRules` relapse fallback and `E5`/`E7` dependency mismatch; delete `box.usdz`, `sci_fi_box.xml`, `hello` string, `Example*Test.kt`, and unused deps; update `README.md` to name **all** AI models used (including Gemini 4 Neon) and drop/cite untraceable claims (`13:04`). | 1–1.5 h | **+1.5 to +2 pts** *(Technical, Polish, Rule compliance)* | `app/src/main/java/com/fogvale/orbitdesk/incident/WarRoom.kt`, `app/src/main/java/com/fogvale/orbitdesk/incident/TriageRules.kt`, `app/src/main/java/com/fogvale/orbitdesk/desk/FocusTimer.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/assets/box.usdz`, `app/src/main/res/drawable/sci_fi_box.xml`, `app/src/test/java/com/fogvale/orbitdesk/incident/TriageRulesTest.kt`, `README.md` | `scripts/check.ps1` passes with new regression tests for `FocusTimer` extreme timestamps, `TriageRules` relapse handling, and single-ticker playback; `README.md` lists Claude Code, Codex, and Gemini 4 Neon; zero unused template files remain in `app/src/main/`. |
