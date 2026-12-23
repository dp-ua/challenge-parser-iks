# ChallengeParser (iks-bot): instructions for the assistant

Telegram bot that tracks athletics competitions registered on https://iks.org.ua/ : competitions, events, heats,
participants, coaches, subscriptions and notifications. Java 21, Spring Boot 3.4.10, Maven, PostgreSQL (prod) / H2 (tests),
Telegram Bots 10.3.0, Jsoup. The owner writes in Russian: **always answer in Russian.** Code, commits, `CONTEXT.md`
and `CHANGELOG.md` are in English; owner files (`docs/plan.md`, `docs/done.md`, `docs/decisions.md`, `docs/ideas.md`,
`docs/design/*`, `ReadMe.md`) are in Russian.

## Start of every conversation (do this before anything else)

1. Read `docs/CONTEXT.md`. It holds all working rules (workflow, branches, commits, code rules, logging rules, commands,
   environment). Follow it exactly; this file only says where to start.
2. **Sync git first**: `git fetch --prune`, `git checkout master`, `git pull --ff-only`, look at `git branch -vv`,
   `git branch --merged master`, `git log --oneline -15` (rule 0 in `CONTEXT.md` Workflow). If git shows finished
   steps that the docs still list as open, update the docs before anything else.
   Then run `git status` and `git branch --show-current`. The owner files `docs/ideas.md` and `docs/decisions.md` may have
   uncommitted owner edits: handle them first as `CONTEXT.md` rule 6 says (commit as `[owner] owner notes`).
3. Read `docs/decisions.md` (open questions), `docs/ideas.md`, `docs/plan.md` (summary table first). Read
   `docs/done.md`, `docs/design/*` and `docs/ops/*` only when needed.

## "Continue step N" (the owner's usual request)

- Find step N in `docs/plan.md`: its section, the first unchecked substep `[ ]`, and the design file named there.
  Do that substep; do not jump ahead.
- Check the branches first (`git branch --list`, `git branch --show-current`, `git log master..<branch>`). One branch per
  step, created from an up-to-date `master`, named like `step-5-coach-persons`. Never commit code to `master`; the owner
  opens and merges pull requests. Do not push or tag unless the owner asks. After every checkout confirm the branch with
  `git branch --show-current`.
- A substep is finished when tests pass (changed classes while working, one full `mvn test` before committing code) and it
  is committed. Then move it from `docs/plan.md` to `docs/done.md`, update the summary table, and say in the final message
  what was verified by tests, what by a run, and what only by reading code.
- Anything the owner did not decide becomes a new question `D<N>` in `docs/decisions.md` with my proposal; do not wait
  for an answer in chat. Never rely on unanswered questions.
- A bug is first investigated (reproduce, read the log, find the root cause), only then fixed
  (skill `systematic-debugging`). A new feature is first designed in `docs/design/` (skill `brainstorming`).

## Hard rules (details in `docs/CONTEXT.md`)

- Never delete, recreate, `git restore` or overwrite `docs/ideas.md` and `docs/decisions.md`; change them in small
  `edit` pieces. Do not touch them while the owner is still writing.
- Never commit tokens, passwords, `.env`, logs. Commit messages in English, lowercase after the label, with a label:
  `[5.1]`, `[docs]`, `[owner]`, `[fix]`, `[refactor]`, `[build]`, `[ci]`; code and docs in separate commits. No co-author
  lines or other assistant signatures in commits and pull requests.
- Production data is never changed by hand; production is read through the recipes in `docs/ops/prod-diagnostics.md`.
- Logging rules are part of the code rules: the server report counts `ERROR` lines, so `ERROR` means "someone must look".
- Windows + git bash. Prod is a Linux host with Docker. Do not run anything against the production database.

## Where things are

| File | Purpose |
|---|---|
| `docs/CONTEXT.md` | working rules and environment |
| `docs/test-rules.md` | rules for writing tests |
| `docs/plan.md` | unfinished work only: summary table, steps, substeps |
| `docs/done.md` | journal of finished work |
| `docs/decisions.md` | open questions to the owner (he answers inline) |
| `docs/ideas.md` | owner's ideas (he appends; mark handled ones, never delete) |
| `docs/design/*.md` | detailed designs of steps |
| `docs/ops/*.md` | production: deploy, log recipes, report script |
| `CHANGELOG.md` | English changelog, Keep a Changelog |
| `ReadMe.md` | what the project is, for people |
