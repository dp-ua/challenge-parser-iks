# Деплой

- Сборка образа: `deploy/01-build.sh` (`docker build -t iks-bot:latest -f deploy/Dockerfile .`), затем копирует
  `docker-compose.yml`, `02-run.sh`, `db/`, `nginx/` в `/home/dp_ua/bots/docker/iks-bot`.
- Запуск: `deploy/02-run.sh` (проверяет переменные `IKS_*`).
- Профиль на проде: `prod` (`application-prod.yml`, БД `iks-db`). Приложение слушает 8181 за nginx.
- Переменные окружения: `IKS_TELEGRAM_BOT_NAME`, `IKS_TELEGRAM_ADMIN_ID`, `IKS_DB_USERNAME`, `IKS_DB_PASSWORD` и токен бота.
- Сертификаты: `deploy/certs-update-manually.txt`.
- Схему меняет Flyway при старте приложения (`db/migration`, на прод первый раз приходит baseline версии 1). Перед релизом с
  новой миграцией сделать дамп БД (`pg_dump` из контейнера `iks-db`) и прогнать `docs/ops/check-migrations.sh`.
- Откат: запустить предыдущий образ. Он безопасен, пока в релизе не было миграций, которые меняют или удаляют схему
  (старый образ таблицу `flyway_schema_history` не замечает, но новые колонки и удалённые таблицы ему не вернуть: тогда
  восстановление из дампа).

Дополнять по мере появления проверенных шагов; непроверенное сюда не писать.
