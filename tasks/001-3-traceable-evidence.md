# 001-3 — War room: traceable evidence, general triage rules, a second real incident

- **Project:** repo root (OrbitDesk, `com.fogvale.orbitdesk`)
- **Branch:** `task/001-incident-war-room` (continue on it)
- **Read first:** `AGENTS.md`, `README.md`, `tasks/001-incident-war-room.md` (run 1, its Done list), `app/src/main/assets/incidents/cloudflare.json`, `app/src/main/java/com/fogvale/orbitdesk/incident/**`, `app/src/main/java/com/fogvale/orbitdesk/Main.kt`, the incident tests
- **Tools and sources:** the repo's Gradle build; two web sources only: https://blog.cloudflare.com/18-november-2025-outage/ and https://aws.amazon.com/message/101925/ (AWS us-east-1, October 2025). No other fetches, no paid APIs, no emulator.
- **Time:** about 90 minutes expected, cap 120 min (stop and report if exceeded)

## Goal

Run 1 built the war room in 12 minutes and passed the check, but Claude's review found three gaps. Every event in `cloudflare.json` is `paraphrase: true` with no `quote`, so a judge cannot see that the replay is the postmortem's own record (run 1's Done 1 asked for a verbatim quote per event). The event times have not been checked against the page. The Triage rules are tied to this incident's event ids, so they are a script, not triage. Run 001-2 stopped before any edit: verbatim quotes for every event would exceed a sensible quotation limit (25 words per web source). So evidence is now traceable by section and time instead of long quotes. This run makes the evidence verifiable and the triage general, and proves both with a second real incident.

## Done

1. Every event in `cloudflare.json` has `section` (the postmortem heading or timeline row it comes from) and its `utc` and `timeApprox` match what the page states; `text` stays a short paraphrase in our own words. At most two events per incident carry a verbatim `quote`, together no more than 25 words per source. List each changed time in the report with the section it comes from.
2. Events carry a small closed set of tags (for example `config-change`, `error-spike`, `detection`, `mitigation`, `rollback`, `recovery`, `dependency`) chosen from the quote. Triage rules match on tags, services and order, never on event ids or incident-specific strings. Tests prove each rule fires and does not fire on synthetic events, independent of either incident file.
3. A second incident file from the AWS October 2025 summary, built the same way (15–40 events, `section` per event, at most 25 quoted words in total, approximate times flagged). The same rules produce sensible ranked hypotheses for it with no code specific to AWS; the report shows the top hypothesis for each incident at three clock points.
4. The Desk lets the user pick the incident (both listed with title and date); switching resets the replay and the selected service, and the runbook checklist is saved per incident.
5. The Logs window shows, for the newest visible event (or a tapped event), its source section and the source line, and the quote where one exists, so the evidence is traceable on screen.
6. Unit tests for `section` present in every event, total quoted words per file at most 25, tags from the closed set, per-incident checklist keys, and every rule; all old tests pass or are updated with the reason in the commit message.
7. `README.md`: both sources, how sections, quotes and tags work, and updated emulator test steps (still marked unchecked on the emulator).
8. `scripts/check.ps1` passes.

## Accepted, do not change

- **Other:** Window placement around the Desk (Logs left, Runbook right, Triage top) and the Notes and Focus timer tools from run 1 and `main`.
- **Other:** Triage is rule-based and says so; no LLM call.

## Do

1. Fix the Cloudflare evidence first and commit; then tags and general rules with tests; then the AWS file; then the picker and README.
2. Commit in small genuine steps with clear imperative messages.

## Do not

- Invent events, times or quotes, or quote more than 25 words per source; if the page gives no time for an event, flag it approximate rather than guess.
- Start the emulator or any device command; push, publish or post.

## Files

- create: `app/src/main/assets/incidents/aws-us-east-1-2025-10.json`, tests under `app/src/test/java/com/fogvale/orbitdesk/incident/**`
- modify: `app/src/main/assets/incidents/cloudflare.json`, `app/src/main/java/com/fogvale/orbitdesk/**`, `README.md`

## Verify

- verify: `scripts/check.ps1` → `[CHECK] PASS unit tests and APK build`
- Media judgment needed: no.

## Report
