# 001 — Incident War Room: replay a real public outage across linked windows

- **Project:** repo root (OrbitDesk, `com.fogvale.orbitdesk`, Kotlin, PICO Spatial SDK 6.3.4)
- **Branch:** `task/001-incident-war-room`, created from `main`
- **Read first:** `AGENTS.md`, `README.md`, `PICO-SPATIAL-AGENTIC-TOOLS.AGENTS.md`, `.claude/skills/spatial-sdk-guideline/`, `.claude/skills/pico-spatial-app-designer/`, `app/src/main/java/com/fogvale/orbitdesk/**`, `app/src/main/AndroidManifest.xml`, `app/build.gradle.kts`
- **Tools and sources:** the repo's Gradle build and the PICO SDK docs and skills in the repo; one web source: the Cloudflare postmortem https://blog.cloudflare.com/18-november-2025-outage/ (if it is unreachable or not a postmortem of a real outage, use the AWS summary https://aws.amazon.com/message/101925/ instead and say so in the report). No other web fetches, no paid APIs, no emulator.
- **Time:** about 150 minutes expected, cap 180 min (stop and report if exceeded)

## Goal

OrbitDesk becomes a spatial incident war room for an on-call engineer, judged in Track A of the PICO Space Program. The judge launches the app and within 20 seconds sees the Desk replaying a real, public outage: a service map with the failing service pulsing, an incident clock, and a button that spawns three linked windows around the Desk — Logs, Runbook and Triage. Every window follows one shared incident state: moving the replay clock or selecting a service changes what all open windows show. The demo uses only the cited public postmortem; nothing about the outage is invented.

## Done

1. `app/src/main/assets/incidents/<id>.json` holds the incident: title, source URL, retrieval date (19 December 2026), services involved, and 15–40 timeline events, each with a UTC timestamp, service, severity, a short text and a `quote` copied verbatim from the postmortem (or `paraphrase: true` when the text is shortened). Where the postmortem gives no exact time, the event says so (`timeApprox: true`) instead of inventing one.
2. A pure-Kotlin incident model (no Android imports) parses that file and provides: replay clock (play, pause, speed ×1/×10/×60, scrub to any event), events visible up to the clock, filter by service, the current impact state per service, and a list of ranked hypotheses. Hypotheses come from deterministic rules over the visible events (for example "error rate rose after a config change on service X"), each citing the event ids that support it; they change as the clock moves. The UI labels this window "Triage" and calls it rule-based, not AI. A `HypothesisSource` interface lets an LLM source be added later; none is called in this run.
3. Desk window: incident title and source line, service map (each service a tile coloured by impact at the clock), incident clock with play, pause, speed and previous/next event, and "Open war room" that opens Logs, Runbook and Triage. Tapping a service tile selects it for all windows.
4. Logs window: events up to the clock, newest first, filtered to the selected service or all, each with time, severity and text; a footer states "Reconstructed from the public postmortem: <source>".
5. Runbook window: a short checklist for this incident type taken from the postmortem's own remediation and follow-up steps (quoted or paraphrased, cited); checked items persist across window close and app restart (SharedPreferences, like the existing note and timer).
6. Windows open placed around the Desk (Logs left, Runbook right, Triage above or wider right — whatever the SDK supports programmatically; check the SDK docs and skills and use the real API, not guesses). If programmatic placement is not available, open them with the SDK default and say so in the report. If the SDK exposes hover or gaze focus on a window or component, highlight the focused window's content; else note it as unverified.
7. Existing Notes and Focus timer keep working and stay reachable from the Desk (for example under "Tools"); their existing tests still pass.
8. Unit tests cover: parsing (including a malformed file), clock and scrub, service filter, impact state, every hypothesis rule (fires and does not fire), runbook persistence encoding. At least 25 new test cases.
9. `README.md`: what the app is now, the source of the incident data with its link, build steps, and numbered emulator test steps that reach the war room in under one minute, each with what the tester should see. Mark which steps are not yet checked on the emulator.
10. `scripts/check.ps1` passes.

## Accepted, do not change

- **Other:** Package `com.fogvale.orbitdesk`, Kotlin, PICO Spatial SDK 6.3.4, Apache 2.0 licence.
- **Other:** Notes and Focus timer behaviour and their saved state (README steps 3–7 of `main`).

## Do

1. Read the postmortem once and write the incident file first; commit it.
2. Build the model and its tests next, then the windows, then README.
3. Commit in small genuine steps with clear imperative messages (one logical step each).
4. Keep UI text readable in a 1920×1080 emulator capture: body text at least the theme's `bodyMedium`, no dense tables.

## Do not

- Start the emulator, `pico-cli app install`, or any device command; the owner's terminal runs them.
- Push, publish, post, or call any LLM or paid API.
- Invent incident facts, times, metrics or log lines. A reconstructed event shows the postmortem's own words.
- Add new dependencies beyond what the PICO SDK template already uses, unless a test library is needed for JSON parsing (prefer `org.json` from Android or kotlinx.serialization if already present).

## Files

- create: `app/src/main/assets/incidents/*.json`, `app/src/main/java/com/fogvale/orbitdesk/incident/**`, matching tests under `app/src/test/java/com/fogvale/orbitdesk/incident/**`
- modify: `app/src/main/java/com/fogvale/orbitdesk/**`, `app/src/main/AndroidManifest.xml` (only to declare the new windows), `README.md`

## Verify

- verify: `scripts/check.ps1` → `[CHECK] PASS unit tests and APK build`
- Media judgment needed: no (the emulator check runs after review, in the owner's terminal).

## Report
