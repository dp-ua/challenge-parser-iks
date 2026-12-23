# Библиотека Telegram-ядра (черновик дизайна)

Статус: **только размышления, не план** (владелец 2026-12-18). Возможно, сначала это будет сделано в EventPlanner.v2
(там выделят и опубликуют библиотеку), и только потом мы вернёмся сюда.
Отложено. Сначала шаг 12 `docs/plan.md`: платформа Java 21, Spring Boot 3.4, Telegram Bots 10.3.0.
Этот документ черновик; вернуться к нему после шага 12.

## Цель

Вынести всё, что нужно любому Telegram-боту на нашем стеке (подключение, очередь и лимиты отправки, разбор и реестр
команд, приём обновлений, права администратора), в отдельную библиотеку на GitHub. Боты (iks-bot, EventPlanner)
подключают её как зависимость. Основа: модуль `core` из `C:\Coding\EventPlanner.v2` (шаг 59 там, `docs/design/core-module.md`).

Не цели: общая БД, локализация, доменные команды, статистика конкретного бота.

## Решения владельца

- Репозиторий: новый, с историей `core` (`git filter-repo`); EventPlanner потом подключает артефакт.
- Публикация: GitHub Packages (нужен токен на чтение у потребителей и в CI).
- Порядок для iks-bot: сначала платформа (Java 21, Spring Boot 3.4, Telegram Bots 10.3.0), потом ядро.
- Команды iks-bot, найденные по подстроке (`partOfStringCommands`, `fullStringCommands`): расширение ядра,
  подключаемый `CommandResolver`.

## Что делается в библиотеке (источник: EventPlanner `core`)

1. Нейтральные имена: `ResilientEventPlannerBot` -> `ResilientBot`; пакет `dp.ua.core.*` -> нейтральный (имя решить).
2. Автоконфигурация Spring Boot (`AutoConfiguration.imports`, `@ConditionalOnMissingBean` на портах); вместо
   сканирования пакетов. Это пересматривает D129 EventPlanner.
3. Порты без значений по умолчанию: `BotChatState`, `ChatAddress`, `ActivitySink`, `MessageTexts`, `BotUpdateListener`.
   Вынести или обобщить `Activity*` и `OutcomeTracker` (сейчас статистика EventPlanner).
4. Новое: `CommandResolver` (подключаемая стратегия поиска обработчика по тексту); по умолчанию `@BotCommand`.
5. Новое: способ узнать результат отправки (`CompletableFuture<Void>` или аналог): нужен очереди уведомлений iks-bot,
   которая решает "отправлено / повторить".
6. Мониторинг-контроллеры и actuator/web опциональны; `api`-зависимости урезать до типов Telegram.
7. Публикация: `maven-publish`, SemVer, теги, CHANGELOG, README с примером, артефакт testFixtures отдельно,
   тест границы (ArchUnit): библиотека не импортирует приложение.

## Что делается в EventPlanner

Заменить `project(':core')` на артефакт, поправить импорты, убрать `scanBasePackages` ядра. Поведение не меняется.

## Что делается в iks-bot

Порядок:

1. Платформа: Java 21, Boot 3.4, Telegram Bots 10.3.0 без смены архитектуры (импорты `...objects.message.Message`,
   `TelegramClient` вместо `TelegramLongPollingBot`).
2. Отправка: `SendMessageEvent`/`SendMessagePerformer`/`MessageCreator.getSendMessageEvent` -> `TelegramMessageService`
   (13 файлов); адаптер `ResponseContainer -> MessageView`; убрать `Thread.sleep` из рассылки; блокировка бота через
   коды Telegram, не по строке.
3. Приём и команды: `CommandInterface`/`Message`/`SelfMessage` -> `CommandHandler`/`CommandContext`; подстрочные команды
   через `CommandResolver`; формат callback data (JSON -> `name|arg`, лимит Telegram 64 байта), переходный парсер для
   старых кнопок.
4. Состояние диалога: `StateService` (небезопасная `HashMap`) -> потокобезопасный сервис с TTL (в ядре или в приложении).
5. Свойства: `telegram.bot.*` ядра; секреты `IKS_*` прежние.
6. Удалить старый код, поднять покрытие.

## Риски

- Скачок Telegram Bots 6 -> 10 ломает импорты и сигнатуры; поэтому отдельный первый шаг.
- Порядок в диспетчере обновлений (слушатель до/после команды, журнал) должен сохраниться.
- Старые кнопки в чатах после смены формата callback data.
- Конфликт по времени с шагом 11 (покрытие тестами): миграцию вести отдельным шагом плана.

## Открытые вопросы

- Имя библиотеки, groupId и базовый пакет.
- Лицензия репозитория (публичный или приватный).
- Что делать с `Activity*` в ядре: обобщить или вынести в приложения.
