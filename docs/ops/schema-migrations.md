# Схема БД: Flyway, как переходили и как работать дальше

Статус: Flyway реализован в ветке шага 8.2 (`V1` = снимок схемы из сущностей, `V2` удаляет `update_status_entity`), на
прод ещё не выкатывался. Проверено 2026-12-24 на локальной БД в WSL (прод не трогали). Решение владельца: Flyway, на
проде baseline, `ddl-auto: validate`, тесты на H2 без Flyway. План: `docs/plan.md`, шаг 8.2.

## Как менять схему теперь

1. Изменил сущность, добавь `src/main/resources/db/migration/V<N+1>__<описание_в_нижнем_регистре>.sql` (нумерация подряд,
   `MigrationFilesTest` ловит дыры и неверные имена). Применённый файл не правят: Flyway сверяет контрольную сумму.
2. Прогнать `docs/ops/check-migrations.sh [схема-прода.sql]`: он поднимает приложение с `ddl-auto: validate` на пустой БД,
   на копии рабочей и на копии схемы прода. Расхождение миграции и сущностей роняет старт (`Schema-validation`).
3. Перед релизом с миграцией: `pg_dump` прода; после деплоя в логе `Migrating schema "public" to version ...`, без `ERROR`.
4. Тесты (H2) строят схему из сущностей, SQL-файлы они не выполняют: корректность SQL проверяет только шаг 2.

Ниже: состояние до перехода и результаты проверки.

## Как устроено сейчас

- Схему создаёт и дополняет Hibernate: `ddl-auto: update` в `application-prod.yml` и `application-dev-postgres.yml`
  (в тестах `create-drop` на H2). Миграций и истории изменений нет. `update` только добавляет таблицы и колонки; не
  удаляет, не переименовывает, не меняет типы и не обновляет `CHECK`-ограничения.
- Схема из сущностей (12 таблиц, одна общая последовательность `domain_element_seq` с шагом 50 для всех `id`, 5
  индексов, внешние ключи с именами вида `fk48tu8...`, один `CHECK` на `notification_queue.status`). Уникальных
  ограничений нет.
- Локальная БД владельца и схема "с нуля из сущностей" **идентичны** (сравнили `pg_dump --schema-only` двух баз, разницы
  нет). Значит, расхождение возможно только у прода: он жил дольше, его `update` шёл через старые версии сущностей и
  Hibernate. Что может отличаться: остатки удалённых колонок, другие типы и длины, нет или устарел `CHECK` на статус
  (`update` его не обновляет: если `CANCELLED` появился позже создания таблицы, запись такого статуса на проде упадёт),
  нет индексов, другие имена внешних ключей. Это проверяет подэтап 8.2a.

## Локальное окружение (WSL)

- Docker в WSL (Ubuntu-20.04), общий контейнер `docker-db-1` (postgres:16, порт 5444, пользователь `postgres`), базы
  `iks_db` (рабочая, около 240 соревнований), `event_planner` (чужая). Прод на PostgreSQL 14, локально 16: для сверки схем
  разница версий не мешает, если сравнивать дампом одной и той же версии `pg_dump` (см. ниже).
- Из git bash команды идут через `wsl -e bash -c '...'`; вывод `wsl` содержит нулевые байты, фильтровать `tr -d '\0'`.
- Приложение локально: профиль `dev-postgres`, переменные `TEST_DB_USERNAME`, `TEST_DB_PASSWORD`,
  `TEST_TELEGRAM_BOT_TOKEN` (не короче 10 символов, иначе падает конструктор `Bot`), `TEST_TELEGRAM_BOT_NAME`,
  `TEST_TELEGRAM_ADMIN_ID`. JVM с часовым поясом `Europe/Kiev` не подключается к PostgreSQL 16 из этого контейнера
  (`invalid value for parameter "TimeZone"`): запускать с `-Duser.timezone=UTC` (или `Europe/Kyiv`).
- Схему из сущностей можно получить, запустив приложение на пустой БД: таблицы создаются до регистрации бота, фальшивый
  токен только даёт ошибки `Cant Connect` после этого.

```bash
# запуск с другой БД и без фоновых задач
mvn -o -q spring-boot:run -Dspring-boot.run.profiles=dev-postgres -Dspring-boot.run.jvmArguments=-Duser.timezone=UTC \
  -Dspring-boot.run.arguments="--spring.datasource.url=jdbc:postgresql://localhost:5444/<db> --app.enable.service=false --server.port=8199"
# дамп схемы и нормализация (убираем комментарии, SET, служебные \restrict)
wsl -e bash -c 'docker exec docker-db-1 pg_dump -U postgres -d <db> --schema-only --no-owner --no-privileges' | tr -d '\r' > schema.sql
grep -vE '^(\|--|SET |SELECT pg_catalog)' schema.sql | cat -s > schema.clean.sql
```

## Проверка Flyway, сделанная 2026-12-24 (черновик в отдельной копии репозитория, в ветку не попал)

Зависимости `flyway-core` и `flyway-database-postgresql` (версии даёт Spring Boot 3.4.10), `V1__baseline.sql` = нормализованный
дамп чистой схемы (197 строк), запуск с `baseline-on-migrate=true`, `baseline-version=1`, `ddl-auto=validate`:

| Сценарий | Результат |
|---|---|
| Пустая БД | Flyway применил V1, Hibernate `validate` прошёл, приложение стартовало |
| Копия рабочей `iks_db` (242 соревнования, без истории Flyway) | Flyway создал историю с записью `BASELINE`, V1 не выполнялся, данные целы, `validate` прошёл |
| Копия с удалённой колонкой `participant_entity.team` | `validate` уронил старт ("missing column"): расхождение схемы не проходит молча |
| `mvn test` с Flyway в classpath, без отключения в тестах | 77 тестов упали (Flyway пытается выполнить PostgreSQL-скрипт на H2) |
| То же с `spring.flyway.enabled: false` в `src/test/resources/application.yml` | 656 тестов зелёные |

Следствия: отключение Flyway в тестовом `application.yml` обязательно; рабочая БД разработчика переходит на Flyway тем же
baseline без пересоздания.

## Сверка схемы прода (подэтап 8.2a, только чтение)

Владелец снимает схему с прода (данных в дампе нет):

```bash
docker exec iks-db pg_dump -U <user> -d iks_db --schema-only --no-owner --no-privileges > /tmp/schema-prod.sql
```

Дальше сверка (в WSL, на локальном контейнере, прод не трогаем): создать пустую БД `iks_prod_schema`, залить в неё
`schema-prod.sql`, снять дамп тем же `pg_dump` 16 и сравнить с дампом чистой схемы из сущностей командой `diff` после
нормализации (см. выше). Результат (список расхождений и что с каждым делать) записывается в `docs/done.md`.

## Результат сверки прода (2026-12-24)

Прод (PostgreSQL 14.10) совпал со схемой из сущностей во всём, кроме лишней таблицы `update_status_entity` (остаток удалённой
сущности `UpdateStatusEntity`). `CHECK` на `notification_queue.status` содержит `CANCELLED`. Сверка шла по `information_schema`,
ограничениям, индексам и последовательностям, а не по тексту дампов: порядок колонок в дампе прода другой (создавались
по мере `update`), на работу это не влияет. Что делать с лишней таблицей: вопрос D15.
