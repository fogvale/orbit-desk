# 003 — Independent judge review of OrbitDesk incident war room

- **Project:** repo root
- **Branch:** `task/003-judge-review` (from main `d740c05`)
- **Read first:** `AGENTS.md`, `README.md`, `C:\Users\admin\Desktop\ventures\PICO\AGENTS.md` (judging criteria and emulator gate), `C:\Users\admin\Desktop\ventures\PICO\PLAN.md` (Track A goal, rival builds), the reports in `tasks/`, screenshots under `out/walkthrough/`, `out/review-002/desk.png`, the code under `app/src/`
- **Tools and sources:** repo only; no emulator, no web, no build beyond `scripts/check.ps1`.
- **Time:** cap 40 min

## Goal

Act as a PICO Space Program Track A judge who has not seen this work: what would stop OrbitDesk winning a main-track prize, and which changes gain the most per hour?

## Done

1. A table: each judging criterion from `..\AGENTS.md`, score 1–10, strongest evidence, main gap; a total and a one-paragraph verdict.
2. Code review of `app/src/main/**`: correctness bugs, input edge cases (window open/close races, replay controls, scenario switch mid-replay, timer), leftovers; each with file:line and a concrete failure scenario.
3. Claim check: every fact in `README.md` traced to code, data or a source file; list anything untraceable.
4. Run `scripts/check.ps1` and report its last line.
5. The top five changes ranked by expected judging gain per hour, each naming files and a judge-visible acceptance test.
6. Write all of this to `tasks/003-judge-review-report.md` and commit only that file.

## Sample first

- **The sample:** Done 1, the score table.
- **If it fails:** report which inputs could not be read.
- **The sample is checked before the rest:** no. Claude reviews the whole run after it ends.

## Accepted, do not change

- **Other:** all code, data, docs and assets in the repo; this run only reads and writes one report file.

## Do

1. Commit only the report file named in Done.

## Do not

- Change any other file, use the emulator, push or publish.

## Files

- modify: `tasks/003-judge-review-report.md` (new)

## Verify

- verify: `scripts/check.ps1` → `[CHECK] PASS unit tests and APK build`
- Media judgment needed: no.

## Report

