# 001-2 — War room: verbatim evidence, general triage rules, a second real incident

- **Project:** repo root (OrbitDesk, `com.fogvale.orbitdesk`)
- **Branch:** `task/001-incident-war-room` (continue on it)
- **Read first:** `AGENTS.md`, `README.md`, `tasks/001-incident-war-room.md` (run 1, its Done list), `app/src/main/assets/incidents/cloudflare.json`, `app/src/main/java/com/fogvale/orbitdesk/incident/**`, `app/src/main/java/com/fogvale/orbitdesk/Main.kt`, the incident tests
- **Tools and sources:** the repo's Gradle build; two web sources only: https://blog.cloudflare.com/18-november-2025-outage/ and https://aws.amazon.com/message/101925/ (AWS us-east-1, October 2025). No other fetches, no paid APIs, no emulator.
- **Time:** about 90 minutes expected, cap 120 min (stop and report if exceeded)

## Goal

Run 1 built the war room in 12 minutes and passed the check, but Claude's review found three gaps. Every event in `cloudflare.json` is `paraphrase: true` with no `quote`, so a judge cannot see that the replay is the postmortem's own record (run 1's Done 1 asked for a verbatim quote per event). The event times have not been checked against the page. The Triage rules are tied to this incident's event ids, so they are a script, not triage. This run makes the evidence verifiable and the triage general, and proves both with a second real incident.

## Done

1. Every event in `cloudflare.json` has a `quote` copied verbatim from the postmortem (one sentence or clause, exact characters), and its `utc` and `timeApprox` match what the page states; `text` stays the short display line. List each changed time in the report with the page's wording.
2. Events carry a small closed set of tags (for example `config-change`, `error-spike`, `detection`, `mitigation`, `rollback`, `recovery`, `dependency`) chosen from the quote. Triage rules match on tags, services and order, never on event ids or incident-specific strings. Tests prove each rule fires and does not fire on synthetic events, independent of either incident file.
3. A second incident file from the AWS October 2025 summary, built the same way (15–40 events, verbatim quotes, approximate times flagged). The same rules produce sensible ranked hypotheses for it with no code specific to AWS; the report shows the top hypothesis for each incident at three clock points.
4. The Desk lets the user pick the incident (both listed with title and date); switching resets the replay and the selected service, and the runbook checklist is saved per incident.
5. The Logs window shows the verbatim quote of the newest visible event (or of a tapped event) with the source line, so the evidence is visible on screen.
6. Unit tests for quotes present and non-empty in both files, tags from the closed set, per-incident checklist keys, and every rule; all old tests pass or are updated with the reason in the commit message.
7. `README.md`: both sources, how quotes and tags work, and updated emulator test steps (still marked unchecked on the emulator).
8. `scripts/check.ps1` passes.

## Accepted, do not change

- **Other:** Window placement around the Desk (Logs left, Runbook right, Triage top) and the Notes and Focus timer tools from run 1 and `main`.
- **Other:** Triage is rule-based and says so; no LLM call.

## Do

1. Fix the Cloudflare evidence first and commit; then tags and general rules with tests; then the AWS file; then the picker and README.
2. Commit in small genuine steps with clear imperative messages.

## Do not

- Invent events, times or quotes; if the page gives no time for an event, flag it approximate rather than guess.
- Start the emulator or any device command; push, publish or post.

## Files

- create: `app/src/main/assets/incidents/aws-us-east-1-2025-10.json`, tests under `app/src/test/java/com/fogvale/orbitdesk/incident/**`
- modify: `app/src/main/assets/incidents/cloudflare.json`, `app/src/main/java/com/fogvale/orbitdesk/**`, `README.md`

## Verify

- verify: `scripts/check.ps1` → `[CHECK] PASS unit tests and APK build`
- Media judgment needed: no.

## Report
