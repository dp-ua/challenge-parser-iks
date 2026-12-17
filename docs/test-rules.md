# Test rules (for the assistant)

Part of the working rules, see `docs/CONTEXT.md`. New tests follow these rules at once; old tests are converted when they
are edited for another reason.

## What a test checks

Our rules and decisions, not other people's code: not binding of yaml values (Spring Boot), not what Lombok generates,
not getters and setters. A test is written for behaviour that can break: update policies, backoff, parsing of real page
shapes, search, notification building, URL change handling.

## Structure

- JUnit 5 + Mockito + AssertJ/JUnit assertions; H2 in PostgreSQL mode for repository tests
  (`src/test/resources/application.yml`, `ddl-auto: create-drop`).
- Tests of a class live in the same package as the class: `X` -> `XTest`.
- Method names say behaviour: `firstFailureIsNotDelayed`, `urlChangeClearsDays`. Use `@DisplayName` when the name is long.
- Arrange-Act-Assert; one reason to fail per test.
- No `Thread.sleep`; time goes through a parameter or a clock (see `UpdateBackoff.isInBackoff(id, now)`).
- No network: the site is never called from a test. Parser tests read saved HTML from `src/test/resources` (keep fixtures
  small, anonymize personal data).

## Style of test code

- Local variables are declared with `var` (the type is visible from the right side or from the factory name).
- Entities, DTOs and other fixtures are created only through test utility classes (`<Family>TestUtils`, for example
  `CompetitionTestUtils.competition()`, `...withUrl(url)`): no `new XEntity()` plus a chain of setters in a test body. A test
  sets only the field that matters for it, through a factory variant or a small `with...` helper.
- Compare whole objects, not field by field: `assertThat(actual).isEqualTo(expected)` when the class has a meaningful
  `equals`, otherwise `usingRecursiveComparison().ignoringFields("id", "created", "updated")`. Field assertions stay only when
  a single field is the point of the test (a status, a counter).
- Null and emptiness checks in assertions go through AssertJ (`isNull()`, `isNotNull()`, `isEmpty()`), in test helpers
  through `Objects`, `StringUtils`, `CollectionUtils`; no `== null` / `!= null`.
- Mocks: `@ExtendWith(MockitoExtension.class)`, `@Mock`/`@InjectMocks`; verify the interaction that is the behaviour
  (`verify(queue).enqueue(id)`), not every call.

## Test data

- Do not repeat long entity set-ups in test bodies: use small helper factories (`NotificationTestUtils` is the example),
  one family of entities per factory class.
- Constants used by several tests are shared; constants of one test stay in it as `private static final`.

## TDD

- A bug fix starts with a failing test that reproduces the bug; a new rule (policy, backoff, parser branch) starts with a
  test. Before replacing a series of checks with a whole-object check, change the expected value and see the test fail.

## Spring context tests

- `@SpringBootTest` only when the wiring is the subject (`SpringAppTest`); everything else is a plain unit test or
  `@DataJpaTest`. Beans that talk to Telegram are mocked; the real bot must never start in a test.

## Temporary tests

- A throwaway check goes to `src/test/java/com/dp_ua/iksparser/tmpcheck`, is never `git add`-ed, and the folder is deleted
  right after the check (a leftover test would fail the full run).
