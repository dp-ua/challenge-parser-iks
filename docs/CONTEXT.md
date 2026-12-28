# CONTEXT (instructions for the assistant, not for the owner)

If the previous conversation is lost: read this file, then `docs/decisions.md`, `docs/ideas.md`, `docs/plan.md` (summary
table first). `docs/done.md` only when needed. This file is English and kept short on purpose. Files for the owner stay in
Russian and detailed. The owner writes in Russian: always answer in Russian.

## Project

ChallengeParser (docker image `iks-bot`): Telegram bot over the data of https://iks.org.ua/ .
Java 21, Spring Boot 3.4.10, Maven, PostgreSQL 14 (prod, container `iks-db`), H2 in PostgreSQL mode (tests), Telegram Bots 10.3.0
(long polling), Jsoup for parsing, Lombok, springdoc (Swagger at `/swagger-ui/index.html`). Schema is
changed only by Flyway migrations (`src/main/resources/db/migration/V<N>__*.sql`, `ddl-auto: validate`; tests and `dev-h2` run without
Flyway): a changed entity needs a new migration, an applied file is never edited, a migration is checked with
`docs/ops/check-migrations.sh` (details `docs/ops/schema-migrations.md`). A data migration is written as code and must be
idempotent.

| File | Purpose |
|---|---|
| `docs/plan.md` | only unfinished work: summary table, substeps with checkboxes |
| `docs/done.md` | journal of finished work, short |
| `docs/decisions.md` | only open questions to the owner (he answers inline under the question) |
| `docs/ideas.md` | owner's ideas; never delete entries, mark handled ones `[перенесено ...]`, `[сделано ...]` |
| `docs/design/*.md` | detailed designs of steps |
| `docs/ops/*.md` | production: diagnostics recipes, report script, deploy notes |
| `docs/test-rules.md` | rules for writing tests |

`docs/superpowers/`, `docs/codemie/`, `.pi/`, `.codemie/` are gitignored tool folders; do not keep project knowledge
there. Anything worth keeping goes to the files above.

## Workflow

0. **Sync with git before starting any work** (before even choosing a step): `git fetch --prune`, `git checkout master`,
   `git pull --ff-only`, then `git branch -vv`, `git branch --merged master`, `git log --oneline -15`. Git is the source of
   truth for what is done and merged. If the log or the merged branches show a step or substep finished that `plan.md`,
   `done.md`, `CHANGELOG.md` or the summary table still show as open, fix the docs first (separate `[docs]` commit),
   then continue. Delete local branches that are merged. Only then go to the step branch.
1. Start of every iteration: `git status`, read `docs/ideas.md` and `docs/decisions.md`. Worthwhile new ideas go to the
   plan or to questions; mark them in `docs/ideas.md`. An answered question: put the consequences into the plan (or here
   if it is a working rule) and **delete the question** from `decisions.md`; the plan keeps no references to closed
   question numbers.
2. Doubts go to the owner as questions in `docs/decisions.md` with my proposal; never rely on unanswered ones and do not
   wait for an answer in chat. Delete nothing without need, unless the owner says so.
3. **Branches.** `master` is the only long-living branch (the old `develop` is not used). One branch per step or substep,
   created from an up-to-date `master` (`git checkout master; git pull --ff-only`), named by the step number plus a few
   words (`step-5-coach-persons`) or by kind (`fix-search-state`, `docs-...`). I never commit code to `master`. The owner
   opens the pull request and merges it on GitHub (CI must be green; merge commit, not squash, so the labels stay in the log).
   Docs-only commits and the owner's notes may go to the branch I am on. I push branches to `origin` only when the owner
   asks, never `master`, never tags.
   **Before any task check the branches**: `git branch --list`, `git branch --show-current`, `git log master..<branch>
   --oneline`. If the branch of the step exists, work on it (rebase on `master` if it moved), do not create a second one.
   After every `checkout` run `git branch --show-current` and compare with the expected name; read, edit and commit
   nothing until it matches.
4. **Commits.** Only finished and tested work. English, say what changed, start with a label in square brackets:
   `[5.1]` substep, `[5]` a whole step, `[docs]` plan and design documents without a step, `[owner]` owner's edits of
   `docs/ideas.md` and `docs/decisions.md`, `[fix]` small fix without a step, `[refactor]`, `[build]` (pom, dependencies,
   version), `[ci]`. Code and docs in separate commits; documents of a step get the step label and `docs:`
   (`[5.1] docs: ...`). **No assistant signature**: no co-author lines or any trailer with my name or model.
   Never commit passwords, tokens, `.env`, log files.
5. A finished substep moves from `plan.md` to `done.md` (2-4 lines: date, what, how verified, commits). No test counts
   in the plan or journal (they go stale). Say which claims are verified by a test or a run and which only by reading code.
   At the end of every step review this file for stale facts.
6. **Owner files `docs/ideas.md`, `docs/decisions.md`.** The owner edits and saves them and never commits. At the start of
   an iteration look at `git diff` of both and commit his edits first as `[owner] owner notes`, then make mine. Check the
   diff for passwords and tokens. If he says "still writing", do not touch them. **Never delete, recreate, `git restore`
   or overwrite them**; change them only with `edit` in small pieces (append a question, mark an idea).
7. **Versions.** SemVer. Until the first tag the version in `pom.xml` stays `2.0-SNAPSHOT`; tags `vX.Y.Z` are set by the
   owner only. `CHANGELOG.md` is English, Keep a Changelog (Added, Changed, Fixed). Every merged step adds entries under
   `Unreleased`. At a release: propose the version and the entries from `git log <last tag>..HEAD --oneline`; bump `pom.xml`
   and move the entries to a dated section before the owner sets the tag.
8. **Bug first investigation.** For any production or test failure: read the real log (recipes in
   `docs/ops/prod-diagnostics.md`), find the root cause, write it in the commit or in `done.md`, only then change code.
   If the log does not show the cause, the first fix is the logging (rule "Logging").

## Editing files

- Use the `edit` tool for changes and `write` for new files; no ad-hoc scripts that rewrite source files.
- Line endings: the repository stores LF; on Windows `core.autocrlf=true` shows CRLF in the working copy. Do not convert by
  hand. `*.sh` must stay LF (`.gitattributes`).
- UTF-8 without BOM. Cyrillic in Russian docs is normal; bot message texts that already live in code stay as they are.
- Verify important edits with `git diff`; the owner's editor can save the same file.

## Code rules

- Packages under `com.dp_ua.iksparser`: `api` (REST), `bot` (commands, views, facades), `dba` (entities, repos, services,
  dto), `service` (parsing, updates, cron), `configuration`, `exception`, `monitor`, `notification`. New code goes to the
  package of its layer; do not add a new top-level package without a note in the design.
- Components use constructor injection through Lombok `@RequiredArgsConstructor`; no field `@Autowired` in new code.
- Settings only through `@ConfigurationProperties` classes in `configuration` (see `CompetitionProperties`), with a value
  and a comment in `application-common.yml`. Secrets only as environment variables (`IKS_*`).
- No magic strings and numbers: constants (`Constants`, `Icon`, enums). Texts of exceptions used once stay in place.
- Null and emptiness checks through `Objects`, `StringUtils`, `CollectionUtils` where a utility fits.
- Local variables are declared with `var`. No raw `== null` / `!= null`: use `Objects.isNull/nonNull`, `StringUtils`, `CollectionUtils`.
- Comments: only "why" (a site or Telegram limit, a workaround, an invariant, the contract of a public method). No step
  numbers, dates or links to `docs/` in comments.
- Parsing the source site is fragile: parse into typed results, never swallow an exception silently, and make an
  unexpected page shape visible in the log (see "Logging").
- When I edit a file for any reason I check it against these rules and refactor a little if that is not hard.
  The same applies to its test: a touched test class is converted to `docs/test-rules.md` (factories, `var`, whole-object checks).

## Logging

The server script counts lines with ` ERROR ` in `file.log` and mails a report; so:

- `ERROR` is only for something a human must look at (a bug, data corruption, a lost message). Expected situations
  (the site answers 404 or 5xx, a page is not published yet, a user input we do not understand, a retry that will happen
  anyway) are `WARN` without a stack trace, or `INFO`/`DEBUG`.
- **The first line of a record explains the cause**: `[<competitionId>] Error updating competition: <ExceptionClass>: <message>`
  plus the root cause. The stack trace follows only for unexpected exceptions (`log.error(msg, e)`).
- Every record that belongs to an object carries its id as the `[id]` prefix (`[4118866]`).
- One failure must not produce a record every few minutes: repeated failures of the same object back off
  (`UpdateBackoff`) or are logged once per period.
- Do not wrap `IOException`/`HttpStatusException` into a bare `RuntimeException`; use a typed exception
  (`PageNotAvailableException`) so the caller can react by type.
- No tokens, passwords, phone numbers or personal data from users in the log.

## Commands and tests

```bash
mvn test                                  # everything, a few minutes
mvn -o -q test -Dtest=ClassNameTest       # one class
mvn -o test -Dtest='*Cron*Test'           # a group
mvn verify                                # tests + JaCoCo check (CI runs this)
```

- Inside an iteration run only the affected tests (changed class `X` -> `XTest`; a changed entity, repo or shared utility ->
  the package). **One full `mvn test` before committing code**, commit only on green. Docs only -> no tests.
- Tests use JUnit 5, Mockito, H2 (`src/test/resources/application.yml`). Rules: `docs/test-rules.md`.
- JaCoCo has a minimum coverage threshold in `pom.xml` (now 0.85); do not lower it, raise it when coverage grows.
- CI: `.github/workflows/github-actions.yml` runs `mvn verify` on every pull request and on pushes to `master`.
- The output of `mvn test` is long; filter it: `mvn -o test 2>&1 | grep -E "Tests run:|BUILD|ERROR\]"`.

## Environment

- Developer machine: Windows, git bash, JDK 21, Maven. Local profile `dev-h2` or `dev-postgres`
  (`application-dev-*.yml`); mock configs in `src/main/resources/mock-configs`.
- Prod: one Linux host with Docker; containers `iks-bot` (this app, port 8181), `iks-db` (PostgreSQL 14),
  `nginx-reverse-proxy`, `certbot`, `pgadmin4_container`, plus unrelated bots. Profile `prod`. Environment variables:
  `IKS_TELEGRAM_BOT_NAME`, `IKS_TELEGRAM_ADMIN_ID`, `IKS_DB_USERNAME`, `IKS_DB_PASSWORD`, token variables of the profile.
- Logs: the container writes `/app/logs/file.log` (volume `iks-bot_bot-data`, UTC, rolled daily at 00:00 UTC, 7 days kept); a root cron
  copies the volume to `/home/dp_ua/bots/logs/iks-bot/` every 15 minutes (`docs/ops/copy-logs.sh`). Right after a deploy read
  `docker exec iks-bot ... /app/logs/file.log`, not the copy. `logs/` is gitignored locally.
- Build and deploy: `deploy/01-build.sh` (docker image `iks-bot:latest`), `deploy/02-run.sh`, `deploy/docker-compose.yml`.
  Details and the log recipes: `docs/ops/`.

## How the application works

Entities: `CompetitionEntity` -> `DayEntity` -> `EventEntity` -> `HeatEntity` -> `HeatLineEntity` (+ `ParticipantEntity`,
`CoachEntity`); subscriptions and the notification queue (`SubscriberEntity`, `NotificationQueueEntity`).

Data flow: `FullCalendarParser` reads the calendar of a year -> competitions (`CompetitionService.saveOrUpdate`; a changed
URL clears the days). `CronCompetitionUpdater` picks competitions by schedule and `CompetitionUpdatePolicy`
(frequent window / frozen / stale) and puts ids into `CompetitionUpdateQueue` (single-threaded `UpdateExecutor`,
one pending update per id). `DataUpdateService.update` downloads the page with `Downloader`, parses it
(`CompetitionPageParser`, `EventPageParser`), saves new days, events, heats, and publishes `SubscribeEvent` when there are
new participants. `UpdateBackoff` slows down scheduled updates of a competition that keeps failing; failures are counted in
`CompetitionEntity.failedUpdateDays` (one per calendar day) and lead to the "stale" state for old competitions.
Notifications: `NotificationProcessor` (cron, mode `LEGACY`/`AGGREGATED`/`BOTH` from `notification.mode`) builds messages
through `NotificationMessageBuilder`.

Bot: `Bot` receives updates; `TextCommandDetectorImpl` parses `/commands`, `CommandProvider` finds the
`CommandInterface`, handlers in `bot/command/impl`; screens are built by `bot/abilities/infoview/*View` and
`bot/abilities/response/content/*`; the dialog state per chat is in `StateService` (used by the search commands).
The competitions menu keeps its filters and page per chat in memory (`CompetitionListStateHolder`, one hour; a Telegram callback is
limited to 64 bytes); a lost state means a new entry into the menu. The order of the cities comes from `CompetitionCityRanking`
(filled competitions first, remembered for 10 minutes).
Admin-only commands extend `AdminAccessCommand` (`TelegramBotProperties.adminId`). A new admin command describes itself (`adminDescription`, `adminButtons`) and appears in `/admin`; descriptions must not contain Markdown characters (`*`, `_`, `[`, backtick).
