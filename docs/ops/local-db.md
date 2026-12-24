# Локальная база для профиля `dev-postgres`

Профиль `dev-postgres` (`src/main/resources/application-dev-postgres.yml`) подключается к
`jdbc:postgresql://localhost:5444/iks_db` с пользователем и паролем из переменных окружения `TEST_DB_USERNAME`,
`TEST_DB_PASSWORD`. На порту 5444 у владельца работает общий локальный контейнер Postgres (на 2026-12-23 `docker-db-1`,
postgres:16); имя смотреть через `docker ps`.

Ошибка `FATAL: database "iks_db" does not exist` значит, что базы в этом контейнере нет: переменная `POSTGRES_DB` образа
срабатывает только при первом создании каталога данных. Создать базу (из WSL или любой консоли с docker):

```bash
docker exec -it docker-db-1 psql -U <TEST_DB_USERNAME> -d postgres -c "CREATE DATABASE iks_db;"
docker exec -it docker-db-1 psql -U <TEST_DB_USERNAME> -d postgres -c "\l"
```

Таблицы создаёт Flyway при старте приложения (`ddl-auto: validate`, см. `schema-migrations.md`; существующая БД получает baseline
без пересоздания). JVM запускать с `-Duser.timezone=UTC`. Если у пользователя нет права `CREATEDB`, выполнить команду
от пользователя `postgres`.

Чистый отдельный контейнер вместо общего:

```bash
docker run -d --name iks-db-local -e POSTGRES_DB=iks_db -e POSTGRES_USER=<user> -e POSTGRES_PASSWORD=<pass> \
  -p 5444:5432 postgres:14-alpine3.18
```

(порт 5444 должен быть свободен). Прод не трогать: рецепты для него в `docs/ops/prod-diagnostics.md`.
