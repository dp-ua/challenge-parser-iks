# Продакшн: как смотреть логи и состояние

Хост: Linux + Docker. Контейнеры: `iks-bot` (приложение, порт 8181), `iks-db` (PostgreSQL 14), `nginx-reverse-proxy`.
**Где лог.** Приложение пишет в именованный том `iks-bot_bot-data` (`/var/lib/docker/volumes/iks-bot_bot-data/_data`, в контейнере
`/app/logs`). Каталог `/home/dp_ua/bots/logs/iks-bot/` ниже - копия: root-cron каждые 15 минут запускает `copy_logs.sh`
(текст в `docs/ops/copy-logs.sh`), копия отстаёт до 15 минут, старые архивы там остаются дольше 7 дней, а время файлов - время
копирования. Сразу после деплоя или перезапуска `grep` по копии ничего не покажет: смотреть настоящий файл:

```bash
docker exec iks-bot grep -E "ERROR|Migrating schema" /app/logs/file.log | tail
docker logs iks-bot 2>&1 | tail -50
```

**Время в логе - UTC** (контейнер), на хосте CET: старт в 11:11 в логе это 12:11 по `date` на хосте. Спринговая ротация: архив
дня создаётся в 00:00 UTC, хранится 7 дней.

Лог приложения: `/home/dp_ua/bots/logs/iks-bot/file.log` (посуточные архивы рядом). Только чтение; на проде ничего не
меняем руками.

```bash
LOG=/home/dp_ua/bots/logs/iks-bot/file.log
```

## Ошибки

```bash
# Сколько и каких ERROR за сутки (одинаковые сгруппированы, время и [id] убраны)
grep " ERROR " $LOG | sed -E 's/^[0-9-]+ [0-9:]+ //; s/\[[0-9]+\]//' | sort | uniq -c | sort -rn | head -20

# Полный стектрейс первой ошибки нужного объекта
grep -A30 "\[4118866\]" $LOG | head -60

# Корневые причины по всем падениям (класс исключения и Caused by)
grep -A40 " ERROR " $LOG | grep -E "Exception|Caused by" | sort | uniq -c | sort -rn | head

# WARN про недоступные страницы сайта (404/5xx)
grep "Competition page is not available" $LOG | tail -20
```

## Конкретное соревнование

```bash
grep "\[<id>\]" $LOG | tail -50            # что происходило
docker exec iks-db psql -U <user> -d iks_db -c "select id,name,url,status,begin_date,end_date,failed_update_days,last_failed_update_date from competition_entity where id=<id>;"
curl -sI "<url>" | head -5                   # отвечает ли сайт
```

Имена таблиц и колонок свериться по схеме: `src/main/resources/db/migration` (Flyway) и сущности `dba/entity`.

## "Кривые" дни (шаг 3.3a, только чтение)

```bash
PSQL="docker exec iks-db psql -U <user> -d iks_db -c"
$PSQL "select count(*) as orphan_days from day_entity where competition_id is null;"
$PSQL "select competition_id, date_id, count(*) from day_entity where competition_id is not null group by 1,2 having count(*)>1 limit 20;"
$PSQL "select count(*) as empty_days from day_entity d where not exists (select 1 from event_entity e where e.day_id=d.id);"
```

Имена таблиц и колонок сверить по схеме (`db/migration`, сущности); результат записать в `docs/done.md`.

## Состояние контейнеров

```bash
docker ps
docker logs --since 1h iks-bot 2>&1 | tail -100
docker logs --since 24h iks-db 2>&1 | grep -i -E "error|violat" | tail
```

## Известный шум

- `IllegalArgumentException: Invalid character found in method name [0x16 0x03 ...]` - сканер стучится по HTTPS на HTTP-порт;
  не баг приложения.
- 404 на `/live` страницы только что созданного соревнования - ожидаемо, WARN, интервал опроса растёт (`UpdateBackoff`).

## Отчёт по ошибкам

Скрипт на сервере присылает отчёт, если ERROR больше порога. Правила логирования, при которых отчёт полезен, в
`docs/CONTEXT.md` (раздел Logging). Сам скрипт добавить сюда: шаг 2.2 в `docs/plan.md`.
