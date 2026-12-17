package com.dp_ua.iksparser.bot.abilities.notification;

import static com.dp_ua.iksparser.bot.Icon.COMPETITION;
import static com.dp_ua.iksparser.bot.Icon.ENOUGH;
import static com.dp_ua.iksparser.service.MessageCreator.SERVICE;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import com.dp_ua.iksparser.bot.command.impl.CommandDeleteMessage;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.bot.command.impl.competition.CommandCompetition;
import com.dp_ua.iksparser.configuration.NotificationConfigProperties;
import com.dp_ua.iksparser.configuration.TelegramBotProperties;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.NotificationQueueEntity;
import com.dp_ua.iksparser.dba.entity.NotificationStatus;
import com.dp_ua.iksparser.dba.repo.NotificationQueueRepository;
import com.dp_ua.iksparser.exception.UserBlockedBotException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationProcessorFacade {

    private static final String FAILED_TO_SEND = "Failed to send telegram message";
    private static final String BOT_BLOCKED = "Bot is blocked by the user";

    private final NotificationQueueService notificationQueueService;
    private final NotificationQueueRepository notificationQueueRepository;
    private final NotificationMessageBuilder messageBuilder;
    private final ApplicationEventPublisher eventPublisher;
    private final TelegramBotProperties telegramBotProperties;
    private final NotificationConfigProperties notationConfigProperties;
    private final TransactionTemplate transactionTemplate;

    /**
     * Not transactional on purpose: sending waits for Telegram, and a transaction open all that time would hold a
     * database connection. Only marking and building the messages runs in a transaction.
     */
    public void processAllPendingNotifications() {
        log.info("Starting notification processing...");

        try {
            var chatIds = notificationQueueRepository.findDistinctChatIdsByStatus(NotificationStatus.NEW);
            log.info("Found {} chats with pending notifications", chatIds.size());
            var filteredChatIds = filterChatsIfNeeded(chatIds);

            filteredChatIds.forEach(this::processChatNotifications);

        } catch (Exception e) {
            log.error("Error in notification processing", e);
        }
    }

    private List<String> filterChatsIfNeeded(List<String> chatIds) {
        if (Boolean.TRUE.equals(notationConfigProperties.getOnlyForAdmin())) {
            var filtered = chatIds.stream()
                    .filter(telegramBotProperties::isAdmin)
                    .toList();
            log.info("Notifications only for admin chats: {} chats after filtering", filtered.size());
            return filtered;
        }
        return chatIds;
    }

    public void processChatNotifications(String chatId) {
        log.debug("Processing notifications for chatId '{}'", chatId);

        var messages = transactionTemplate.execute(status -> buildMessages(chatId));
        if (CollectionUtils.isEmpty(messages)) {
            return;
        }

        var allSent = true;
        for (int i = 0; i < messages.size(); i++) {
            var message = messages.get(i);
            var keyboard = buildNotificationKeyboard(message.getCompetition());

            var outcome = sendNotification(chatId, message.getText(), keyboard);

            switch (outcome) {
                case SENT -> {
                    notificationQueueService.markAsSent(message.getNotificationIds());
                    log.debug("Sent message about competition '{}' with {} notifications",
                            message.getCompetition().getName(),
                            message.getNotificationIds().size());
                }
                case RETRY -> {
                    notificationQueueService.markAsFailed(message.getNotificationIds(),
                            FAILED_TO_SEND, notationConfigProperties.getAggregated().getMaxRetries());
                    allSent = false;
                }
                case REFUSED -> {
                    notificationQueueService.markAsError(message.getNotificationIds(), BOT_BLOCKED);
                    allSent = false;
                }
            }

            if (i < messages.size() - 1) {
                sleepBetweenMessages();
            }
        }

        if (allSent) {
            log.info("Successfully sent all {} messages to chatId '{}'",
                    messages.size(), chatId);
        } else {
            log.warn("Some messages failed to send to chatId '{}'", chatId);
        }
    }

    /** Needs a transaction: the graph of the notifications is read lazily while the messages are built. */
    private List<NotificationMessage> buildMessages(String chatId) {
        var marked = notificationQueueService.markAsProcessing(chatId);
        if (marked == 0) {
            log.debug("No notifications to process for chatId '{}'", chatId);
            return List.of();
        }

        var notifications = notificationQueueService.getProcessingNotifications(chatId);

        if (notifications.isEmpty()) {
            log.warn("No PROCESSING notifications found for chatId '{}', possible race condition", chatId);
            return List.of();
        }

        var byCompetition = notifications.stream()
                .collect(Collectors.groupingBy(
                        n -> n.getHeatLine().getHeat().getEvent().getDay().getCompetition(),
                        Collectors.toList()
                ));

        var messages = messageBuilder.buildAggregatedMessages(byCompetition);

        log.info("Built {} messages for chatId '{}'", messages.size(), chatId);
        return messages;
    }

    private void sleepBetweenMessages() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted while waiting between messages");
        }
    }

    @Transactional
    public void resetStuckNotifications(int minutesThreshold) {
        var threshold = LocalDateTime.now().minusMinutes(minutesThreshold);

        var stuckNotifications =
                notificationQueueRepository.findByStatus(NotificationStatus.PROCESSING)
                        .stream()
                        .filter(n -> n.getCreated().isBefore(threshold))
                        .toList();

        if (!stuckNotifications.isEmpty()) {
            log.warn("Found {} stuck notifications, resetting to NEW",
                    stuckNotifications.size());

            var ids = stuckNotifications.stream()
                    .map(NotificationQueueEntity::getId)
                    .toList();

            notificationQueueService.resetStatus(ids, NotificationStatus.NEW);
        }
    }

    @Transactional
    public void cleanupOldNotifications(int daysOld) {
        var threshold = LocalDateTime.now().minusDays(daysOld);
        var deleted = notificationQueueRepository.deleteByProcessedAtBefore(threshold);

        if (deleted > 0) {
            log.info("Cleaned up {} old notifications", deleted);
        }
    }

    private InlineKeyboardMarkup buildNotificationKeyboard(CompetitionEntity competition) {
        var keyboard = new InlineKeyboardMarkup();
        var rows = new ArrayList<List<InlineKeyboardButton>>();

        var row1 = new ArrayList<InlineKeyboardButton>();
        var competitionButton = SERVICE.getKeyboardButton(
                COMPETITION + " Переглянути змагання",
                CommandCompetition.getCallbackCommand(competition.getId())
        );
        row1.add(competitionButton);
        rows.add(row1);

        var row2 = new ArrayList<InlineKeyboardButton>();
        var hideButton = SERVICE.getKeyboardButton(
                "Сховати" + ENOUGH,
                "/" + CommandDeleteMessage.command
        );
        row2.add(hideButton);
        rows.add(row2);

        keyboard.setKeyboard(rows);
        return keyboard;
    }

    private enum DeliveryOutcome {
        SENT,
        /** Failed, but a later try may succeed. */
        RETRY,
        /** The user blocked the bot, a retry is pointless. */
        REFUSED
    }

    /**
     * Publishes the message and waits until the sender confirms that Telegram accepted it: the sending itself is
     * asynchronous, and without the answer a failed send would be recorded as sent.
     */
    private DeliveryOutcome sendNotification(String chatId, String messageText, InlineKeyboardMarkup keyboard) {
        var delivery = new CompletableFuture<Void>();
        var timeout = notationConfigProperties.getAggregated().getDeliveryTimeout();
        try {
            var request = SERVICE.getSendMessageEvent(chatId, messageText, keyboard, null);
            eventPublisher.publishEvent(
                    new SendMessageEvent(this, request.getMessage(), request.getMsgType(), delivery));
            delivery.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            return DeliveryOutcome.SENT;
        } catch (ExecutionException e) {
            if (e.getCause() instanceof UserBlockedBotException) {
                log.warn("Chat '{}' blocked the bot, its notifications are not sent", chatId);
                return DeliveryOutcome.REFUSED;
            }
            log.warn("Telegram did not accept the message for chatId '{}': {}", chatId, e.getCause().toString());
            return DeliveryOutcome.RETRY;
        } catch (TimeoutException e) {
            log.warn("No answer from Telegram for chatId '{}' in {}", chatId, timeout);
            return DeliveryOutcome.RETRY;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted while sending to chatId '{}'", chatId);
            return DeliveryOutcome.RETRY;
        } catch (Exception e) {
            log.warn("Could not publish the message for chatId '{}': {}", chatId, e.toString());
            return DeliveryOutcome.RETRY;
        }
    }

}
