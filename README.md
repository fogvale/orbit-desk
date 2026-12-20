# OrbitDesk

OrbitDesk is a spatial incident war room for the PICO OS 6 Emulator, built in Kotlin with PICO Spatial SDK 6.3.4. Choose a public outage on the Desk and replay it offline. Select a service to filter Logs, review related evidence in Triage and follow the latest event alongside the Runbook checklist.

## Incidents and evidence

Both [incident files](app/src/main/assets/incidents) contain 19 events and four follow-up actions each. Both sources were retrieved on 19 December 2026.

- [Cloudflare, 18 November 2025](https://blog.cloudflare.com/18-november-2025-outage/) distinguishes the first network failures at 11:20 UTC from customer HTTP errors in the 11:28 timeline row. The bypass uses the 13:05 timeline row. The checklist follows the remediation section.
- [AWS us-east-1, 19–20 October 2025](https://aws.amazon.com/message/101925/) covers DynamoDB, EC2 and Network Load Balancer (NLB). The picker uses local dates. Logs preserve the original PDT times alongside section names. Adding seven hours puts all events on 20 October UTC. The checklist follows the action items just before the closing section.

Logs show each event’s paraphrase, source section or timeline row, and any short verbatim excerpt in quotation marks. The footer gives the source URL. Each file allows two excerpts at most, totaling up to 25 words. Times have minute precision. ≈ marks an inferred start or approximate time, including AWS milestones reported as reached by a given minute. Events at the same time appear together.

Service grouping, severity, impact and tags are editorial annotations. Unknown means no impact report yet. The permission change is grouped with Bot Management and the incident call with Workers KV. The closed tag set is `config-change`, `error-spike`, `dependency`, `detection`, `response`, `mitigation`, `rollback` and `recovery`. A dependency names its upstream service in `dependsOn`.

Rule-based Triage ranks successful rollback after a change first, then improvement with mitigation after errors (never citing a recovery older than a later relapse), then failures in a documented upstream service (at or before downstream errors, or logged while downstream is still failing when the upstream's own dependency was already failing), then the first error after a change. It uses only visible evidence. IDs reference Logs; when a service filter is active, evidence from another service is labeled with its service name. These are hypotheses, and no model or external service runs. Checklist progress stays on the device, keyed by source URL.

## Build

Requirements: JDK 21, Android SDK 35, Node 20+ and `npm install -g @picoxr/pico-cli`.

```shell
pico-cli setup --agent-tool claude-code --region row --yes
powershell -ExecutionPolicy Bypass -File scripts/check.ps1
```

The APK is written to `app/build/outputs/apk/debug/`. CI builds it by hand or on a release tag (see Actions artifacts). Unit tests run locally before every push through `.githooks/pre-push`; enable it once with `git config core.hooksPath .githooks`.

## Run in the emulator

```shell
pico-cli emulator install
pico-cli emulator start
pico-cli app install app/build/outputs/apk/debug/app-debug.apk
pico-cli app launch com.fogvale.orbitdesk
```

`scripts/smoke-emulator.ps1` runs the install, launch and screenshot steps in one go on Windows. If `pico-cli emulator start` fails with "No installed version matches '6.3.0'", run `scripts/fix-emulator-version.ps1` first: the 6.3.1 Windows bundle ships a `source.properties` that says 6.3.0.

## Emulator test steps

**First 20 seconds.** The Desk opens with two dated incidents. Cloudflare plays immediately at one incident minute per second. Core proxy and Access pulse red. Press **Open war room** to surround the Desk with Logs on the left, Runbook on the right and Triage above. Press **Pause** to inspect the evidence. If you let it run, Workers KV becomes Affected about 12 seconds into playback.

Verified on the PICO OS 6 Emulator at 1920×1080. The focused panel has a blue outline. Hover over an unselected service for a teal outline and select it for a blue border. Scroll inside Logs to reach earlier rows. On repeat runs, use **Undo** to clear previously completed actions before testing a fresh checklist.

1. Launch OrbitDesk. Look for both dated incident buttons and a compact **Tools** button at the bottom (no timer line when idle). Cloudflare starts at 11:20 UTC at ×60. Core proxy and Access pulse.
2. Press **Open war room**. Look left for Logs, right for Runbook and above for rule-based Triage. Desk switches to **Close war room** while all three panels are open. All show the Desk time. Check the focused window outline and service tile hover feedback.
3. **Pause** and select **Workers KV**. Check the tile border, filtered Logs and Triage, and latest matching Runbook event. Before 11:32, expect empty results; at 11:32, cross-service evidence is labeled with its service (`E4 (Core proxy), E7`).
4. Choose **All services**. Use **Previous** or **Next** to reach 13:05. KV and Access show Improving. At 14:24 compare the top suggestion with E1 and E14 in Logs. Check the timeline rows, quotes and Cloudflare URL. Step back to 13:37 and the rollback result disappears.
5. Cycle through ×1, ×10 and ×60. Press **Play** and check that all clocks advance together. At 17:06 all tiles show Restored and playback stops.
6. Mark the first Runbook action **Done**, select **Access**, then choose **AWS us-east-1**. Expect a paused clock at 06:48 UTC, ×60, all services, AWS citations and a separate checklist. Check A1 and A2 in Logs against Triage.
7. Advance to 08:15. Look for the DynamoDB mitigation suggestion, the approximate marker and original PDT time in Logs. Mark only the second AWS action done. Switch back to Cloudflare and check the active 11:20 clock at ×60 (same as on launch) and the first action still checked.
8. Close Runbook and reopen via **Open war room**, then press **Close war room** to close all three panels at once. Restart the app, reopen the panels and revisit both incidents. Verify each retains its own check marks and **Undo** controls.

### Notes and Focus timer regression

Notes and Focus timer live behind the **Tools** button on Desk and open below the Desk (side by side when both are open), so they never overlap Logs or Runbook.

1. Start the emulator and install the APK as above.
2. Launch OrbitDesk from the app library. The Desk window opens with no timer line while idle.
3. Press **Tools**, then press **Open** next to Notes: a Notes window opens below the desk with a blue focus outline when focused. Type a note.
4. Press **Open** next to Focus timer: a timer window opens below the desk (to the left of Notes if Notes is open) with a blue focus outline when focused. Press **Start**; the countdown runs and Desk shows `Timer: mm:ss` beside **Tools**. Press **Close** next to Focus timer: the Desk timer keeps counting down.
5. Press **Close** next to either tool, or press **Hide tools** to collapse the tool rows.
6. Close OrbitDesk and launch it again, then press **Tools** and open Notes: the note typed in step 3 is still there.
7. Start the focus timer, close OrbitDesk and launch it again: the Desk shows the countdown still running, minus the time the app was closed. Once a countdown expires (including while closed), it resets to idle and Desk shows no timer line.

## AI agents used

- Claude Code (Claude Opus 5.5) with the PICO Spatial agentic tools plugin installed by `pico-cli setup`.
- OpenAI Codex (GPT-6 / GPT-6.3-Astra medium) implemented the incident replay and linked windows using the local PICO SDK guidance.
- Google Antigravity (Gemini 4 Neon medium) improved Desk readability, produced the independent judge review, and implemented the review fixes.

## License

Apache 2.0, see [LICENSE](LICENSE).
