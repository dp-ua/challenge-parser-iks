# Changelog

All notable changes to ChallengeParser (iks-bot) are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project follows
[Semantic Versioning](https://semver.org/). Tags (`vX.Y.Z`) are set by the owner only. There are no tags yet; the
version in `pom.xml` is `2.0-SNAPSHOT`.

## [Unreleased]

### Added

- Competitions menu: filters by city (cities with the most filled competitions first), month, year and filled/not filled.
  Each filter rotates in a circle through "all"; month and year start from the current ones. The list shows the active
  filters and the page, has jumps to the future, today and the past (only when there is more than one page), and "back"
  from a competition returns to the same page. The page size is `competition.menu-page-size` (default 3).
- Admin commands `/updatedetails <competition id> | closest | all` (load competition details on demand; `all` skips
  frozen competitions like the daily job) and `/admin` (the list of admin commands with descriptions and buttons for ready
  calls; a new admin command appears there when it describes itself).
- `PageNotAvailableException` and `UpdateBackoff`: scheduled updates of a competition that keeps failing slow down
  (20 min up to 6 h) and reset after a success.
- Project documentation for working with an assistant: `AGENTS.md`, `docs/` (context, plan, journal, decisions, ideas, test
  rules, design, ops).

### Fixed

- A failed subscribe or unsubscribe action (unknown participant) is now reported to the user and logged as a warning with
  the cause instead of being swallowed in the log; the action runs only in the participant commands that use it.
- Buttons of the competitions menu no longer produce `ERROR ... No enum constant ActionType` in the log: the menu has its
  own callback key `la` (the key `a` stays the subscription action), and the action parser ignores values it does not own.
- A day of a competition is identified by its `dateId`: when the organizer renames a day on the site the stored day gets the
  new labels instead of a second day with the same date appearing next to it.
- A changed competition URL now deletes the old days with their events, heats and heat lines (they were only detached
  before), together with the queued notifications that pointed at them.
- Notification sending no longer holds a database transaction while waiting for Telegram; the schedule is read from
  `notification.processor.cron-pattern` (the default is the schedule that was hard-coded before).
- A chat that blocked the bot is now unsubscribed also when Telegram refuses an edit, delete or chat action request,
  not only a new message; blocking is logged without an ERROR line.
- Searching coaches, participants and competitions by text with `%` or `_` found nothing (double escaping) or matched
  everything (no LIKE escape for participants); now these characters match literally.
- The competition list no longer fails on an empty database, the status filter no longer fails on a competition without
  status, and the surname search inside a competition treats `%` and `_` literally.

### Changed

- Removed the explicit `PostgreSQLDialect` from the `prod` and `dev-postgres` profiles (Hibernate detects it; no more HHH90000025 warning).

- The database schema is now managed by Flyway migrations (`db/migration`); Hibernate only validates it (`ddl-auto: validate`).
  The existing schema is the baseline (version 1); the unused table `update_status_entity` (a leftover of the removed update
  journal) is dropped by `V2`. Tests and the `dev-h2` profile run without Flyway.

- Telegram Bots library 6.9.0 -> 10.3.0 (`telegrambots-longpolling` + `telegrambots-client`): updates are received by a
  long polling consumer, requests go through `TelegramClient`; a user who blocked the bot is still recognised although
  the library now puts the method name before the Telegram description.
- Platform: Java 21 and Spring Boot 3.4.10 (was Java 17 and 3.1.2), springdoc 2.6.0, JaCoCo 0.8.12; Docker images
  and CI use JDK 21. The H2 and PostgreSQL driver versions now come from Spring Boot.
- Notifications that Telegram did not accept are sent again on the next processor run, up to
  `notification.aggregated.maxRetries` (3) times, then marked as errors; a user who blocked the bot is not retried.
  The processor waits for Telegram's confirmation (`notification.aggregated.deliveryTimeout`) before it marks a
  notification as sent.
- The old notification mode (`notification.mode` `LEGACY`/`BOTH`) is removed; only the aggregated notifications remain.
- Notification queue: subscribers of all participants of an update are loaded with one request and the queue records
  are saved in one batch; a failure of the queue is logged as an error and does not fail the competition update.
- Notification queue logging: one `Notification queue: participants N, with subscribers M, notifications queued K` line
  per update instead of an INFO line per participant.
- An empty competition page before the start date no longer counts for the update backoff, so the schedule is picked
  up within 20 minutes after it is published; the cron summary shows how many competitions have no usable URL.
- A competition page answering HTTP 404/5xx is logged as one WARN line with the status and URL instead of an ERROR with
  a stack trace; other update errors carry the exception class and root cause in the first line.
- Log noise reduced: bot session, message events and typing actions moved to DEBUG.
- Competition update log lines about a page without days or a parsing error carry the competition URL; the periodic
  "Competitions: 0" summary of the cron jobs is logged at DEBUG.
- Old competitions: frequent updates only inside a window, finished old competitions are frozen or marked stale.
- Competition updates run one by one in a single-threaded executor with a queue (no concurrent update of one competition).
- Participants search reworked.
