# Шаг 12. Обновление платформы: Java 21, Spring Boot 3.4, Telegram Bots 10.3.0

Подэтап 12.1. Цель: версии как в `C:\Coding\EventPlanner.v2` (Java 21, Spring Boot 3.4.10, Lombok 1.18.36,
telegrambots 10.3.0, emoji-java 5.1.1). Архитектуру бота не меняем: только версии, импорты и API библиотеки.

## 1. Решение: два этапа, а не один

Этап A (12.2): Java 21 + Spring Boot 3.4 при Telegram 6.9.0. Этап B (12.3-12.5): Telegram 6.9.0 -> 10.3.0.
Причина: два независимых источника поломок (платформа и Telegram API) не смешиваются; после этапа A `master` можно
выкатить на прод и проверить отдельно, откат проще. Каждый этап это отдельный PR (ветка этапа A:
`step-12-platform-upgrade`, этапа B: `step-12-telegram-10`, создаётся от `master` после слияния A).

## 2. Инвентаризация использования `org.telegram` (main)

51 файл (31 в `main`, 20 в `test`). Реальных точек соприкосновения мало, остальное это клавиатуры:

| Область | Файлы | Что используется | Что меняется в 10.x |
|---|---|---|---|
| Приём | `Bot`, `ReceivedMessage` | `TelegramLongPollingBot`, `onUpdateReceived(Update)` | `LongPollingSingleThreadUpdateConsumer.consume(Update)`; токен и имя бота больше не в базовом классе |
| Подключение | `AppConfig`, `BotController` | `TelegramBotsApi(DefaultBotSession.class)`, `registerBot`, `BotSession` | `TelegramBotsLongPollingApplication.registerBot(token, consumer)`; `BotSession` и `TelegramBotsApi` исчезают; цикл переподключения в `BotController` переделать |
| Отправка | `SendMessagePerformer` | `bot.execute(BotApiMethod)`, `TelegramApiException`, текст ошибки `[403] Forbidden...` | `TelegramClient` (`OkHttpTelegramClient(token)`), `client.execute(...)` (проверенный `execute` для `BotApiMethod`); проверить, что текст исключения при блокировке бота не изменился (тест) |
| Создание методов | `MessageCreator`, `FacadeMethods`, `*Facade*`, `*View`, `Response*` (около 21 `new ...`) | `new SendMessage()` + сеттеры, `EditMessageText`, `DeleteMessage`, `SendChatAction`, `AnswerCallbackQuery`, `SetMyCommands`, `BotCommand` | сеттеры и пустые конструкторы заменены на `builder()`; в 10.x у методов обязательные поля проверяются при `build()` |
| Клавиатуры | 19 файлов `InlineKeyboardMarkup`, 13 `InlineKeyboardButton` | `new InlineKeyboardMarkup()`, `setKeyboard`, `InlineKeyboardButton` с сеттерами | `InlineKeyboardMarkup.builder().keyboard(rows)`, `InlineKeyboardButton.builder().text().callbackData().build()`; `InlineKeyboardRow` для строк |
| Модели | `ReceivedMessage`, `NotificationProcessorFacade`, `StateService`, `CommandDeleteMessage`, `CommandProvider` | `Update`, `Message`, `User`, `ChatMemberUpdated`, `ChatMember`, `BotCommand` | пакет `Message`: `org.telegram.telegrambots.meta.api.objects.message.Message`; прочее в основном без изменений |

Тесты: 20 файлов используют те же классы (больше всего `InlineKeyboardButton/Markup`, `SendMessage`, `EditMessageText`).
Конвертируются вместе с кодом (12.5), правила `docs/test-rules.md` соблюдаем.

Образец рабочего решения: `C:\Coding\EventPlanner.v2\core\src\main\java\dp\ua\core\bot\` (`TelegramBotConfiguration`,
`ResilientEventPlannerBot`, `BotConnectionManager`) и `docs/telegram-springboot-v10.3.0.md` того проекта.
Перед 12.3 прочитать их целиком; копировать код не нужно, берём идею (регистрация, обработка отказа сети).

## 3. Зависимости (этап A и B)

| Что | Сейчас | Цель | Замечание |
|---|---|---|---|
| Java | 17 | 21 | `java.version` и `maven.compiler.*`; на машине разработчика уже JDK 21 |
| Spring Boot parent | 3.1.2 | 3.4.10 | Hibernate 6.6, Spring Data 3.4, Jackson 2.18 |
| Lombok | из parent | 1.18.36 (из parent 3.4) | нужен >= 1.18.30 для Java 21 |
| springdoc | 2.3.0 | 2.6.0 или выше | для Boot 3.4 |
| H2 | 2.2.224 (закреплена) | убрать закрепление, брать из parent | проверить режим PostgreSQL в тестах |
| PostgreSQL JDBC | 42.7.3 (закреплён) | проверить, можно ли убрать закрепление | сервер на проде 14, драйвер совместим |
| JaCoCo | 0.8.11 | 0.8.12 или выше | поддержка байткода 21 |
| org.json | 20240303 | оставить | |
| jsoup, emoji-java | 1.17.2, 5.1.1 | оставить | emoji-java совпадает с EventPlanner |
| telegrambots | 6.9.0 | `telegrambots-longpolling` + `telegrambots-client` 10.3.0 (этап B) | |
| Docker (build) | `maven:3.8.4-openjdk-17` | `maven:3.9-eclipse-temurin-21` | |
| Docker (run) | `eclipse-temurin:17-jre-alpine` | `eclipse-temurin:21-jre-alpine` | |
| CI | `[ver17]`, JDK 17 дважды | JDK 21 | `.github/workflows/github-actions.yml` |

## 4. Что проверять на этапе A (Boot 3.4)

- Схема БД не меняется: до и после выгрузить DDL (H2-тесты: `spring.jpa.properties.hibernate.hbm2ddl.*` в файл, либо
  `SchemaExport`) и сравнить; на прод ничего не запускать. Hibernate 6.6 может изменить типы колонок по умолчанию
  (`String` длиннее 255, `LocalDateTime`, `Instant`): если будет diff, фиксируем явным `columnDefinition`/`@Column`,
  а не принимаем молча.
- Запросы (`@Query`, derived queries), `ApplicationEvent` + `@Async` (исполнитель `SendMessagePerformer`),
  `@Scheduled`, `@ConfigurationProperties` (`CompetitionProperties`, `TelegramBotProperties`).
- `@MockBean`/`@SpyBean` в 3.4 помечены устаревшими, но работают; замену на `@MockitoBean` не делаем (отдельная задача).
- Формат логов и ERROR-политика не должны измениться (отчёт сервера считает ` ERROR `).
- Предупреждения компилятора Java 21 (устаревшие API) смотрим, чинить только то, что не собирается.

## 5. Что проверять на этапе B (Telegram 10)

- Приём обновлений в одном потоке (`SingleThread`): обработчик только публикует `GetMessageEvent` и сразу возвращается,
  как сейчас; тяжёлая работа остаётся в `@Async`.
- Переподключение при сбое сети: сейчас `BotController.botConnect` рекурсивно повторяет после паузы
  `reconnectTimeout`; в 10.x ошибки регистрации и разрыв long polling обрабатываются иначе: решить по образцу
  EventPlanner (и убрать рекурсию в любом случае).
- Блокировка бота пользователем: сообщение исключения `[403] Forbidden: bot was blocked by the user` (на нём держится
  `SendMessagePerformer.refusal`); написать тест на реальный текст из 10.x.
- Лимиты и поведение `SendChatAction`, `AnswerCallbackQuery`, `SetMyCommands` не меняются.
- Токен и имя бота переходят из `Bot` в конфигурацию клиента и регистрации; свойства `TelegramBotProperties` остаются.

## 6. Риски

1. Long polling на проде: ошибка = бот молчит. Защита: 12.6 (живой запуск с тестовым токеном) до PR этапа B.
2. Схема БД: см. раздел 4, сравнение DDL обязательно.
3. Объём правок клавиатур (около 30 файлов) механический, но большой: делать по слоям (сначала `MessageCreator` и
   `FacadeMethods`, потом `*View`), после каждого слоя компиляция и тесты.
4. Покрытие JaCoCo (порог 0.85) не снижать; перенос тестов на новые типы не должен терять проверки.

## 7. Порядок и проверка

| Подэтап | Результат | Проверка |
|---|---|---|
| 12.2 | PR этапа A: Java 21, Boot 3.4, Dockerfile, CI | `mvn verify`, сравнение DDL, сборка docker-образа локально (если есть Docker) |
| 12.3 | приём и подключение на 10.3.0 | компиляция, тесты подключения, запуск локально |
| 12.4 | отправка и клавиатуры на 10.3.0 | компиляция, тесты |
| 12.5 | тесты на новых типах | `mvn verify`, JaCoCo не ниже порога |
| 12.6 | живой бот | команда, кнопка, edit, delete, блокировка, подписка и уведомление |
| 12.7 | документы | `CONTEXT.md`, `ReadMe.md`, `CHANGELOG.md`, `done.md`, закрыть 8.1 |

## 8. Решения владельца

Два PR (сначала Java 21 + Boot 3.4, потом Telegram 10.3.0). Тестовый токен не выдаётся: живую проверку (12.6) делает владелец на своём локальном запуске.
