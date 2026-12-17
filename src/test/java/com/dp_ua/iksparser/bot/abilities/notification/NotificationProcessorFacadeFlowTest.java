package com.dp_ua.iksparser.bot.abilities.notification;

import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestCompetition;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestEvent;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestHeat;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestHeatLine;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestNotification;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestParticipant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.configuration.NotificationConfigProperties;
import com.dp_ua.iksparser.configuration.TelegramBotProperties;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.NotificationQueueEntity;
import com.dp_ua.iksparser.dba.entity.NotificationStatus;
import com.dp_ua.iksparser.dba.repo.NotificationQueueRepository;
import com.dp_ua.iksparser.exception.UserBlockedBotException;
import com.dp_ua.iksparser.testdata.DayTestUtils;

/** Sending, filtering and cleaning of the notification queue in {@link NotificationProcessorFacade}. */
class NotificationProcessorFacadeFlowTest {

    private static final String ADMIN_CHAT = "admin-chat";
    private static final String USER_CHAT = "user-chat";
    private static final long FIRST_ID = 1L;
    private static final long SECOND_ID = 2L;

    private NotificationQueueService queueService;
    private NotificationQueueRepository repository;
    private NotificationMessageBuilder messageBuilder;
    private ApplicationEventPublisher publisher;
    private TelegramBotProperties botProperties;
    private NotificationConfigProperties config;
    private NotificationProcessorFacade facade;

    @BeforeEach
    void setUp() {
        queueService = mock(NotificationQueueService.class);
        repository = mock(NotificationQueueRepository.class);
        messageBuilder = mock(NotificationMessageBuilder.class);
        publisher = mock(ApplicationEventPublisher.class);
        botProperties = mock(TelegramBotProperties.class);
        config = new NotificationConfigProperties();
        facade = new NotificationProcessorFacade(queueService, repository, messageBuilder, publisher, botProperties, config,
                new TransactionTemplate(mock(PlatformTransactionManager.class, RETURNS_DEEP_STUBS)));
        when(botProperties.isAdmin(ADMIN_CHAT)).thenReturn(true);
        telegramAnswers(delivery -> delivery.complete(null));
    }

    /** The sender of the messages (SendMessagePerformer in the application) reports the outcome of every send. */
    private void telegramAnswers(java.util.function.Consumer<java.util.concurrent.CompletableFuture<Void>> outcome) {
        doAnswer(invocation -> {
            outcome.accept(((SendMessageEvent) invocation.getArgument(0)).getDelivery());
            return null;
        }).when(publisher).publishEvent(any(SendMessageEvent.class));
    }

    /** A notification whose heat line sits in a full chain up to the competition. */
    private NotificationQueueEntity notification(String chatId, long id, CompetitionEntity competition) {
        var day = DayTestUtils.day(1);
        day.setCompetition(competition);
        var event = createTestEvent();
        event.setDay(day);
        var heat = createTestHeat();
        heat.setEvent(event);
        var participant = createTestParticipant();
        var heatLine = createTestHeatLine(participant, heat);
        heatLine.setHeat(heat);
        var notification = createTestNotification(chatId, participant, heatLine);
        notification.setId(id);
        return notification;
    }

    private static NotificationMessage message(CompetitionEntity competition, long... notificationIds) {
        return NotificationMessage.builder()
                .competition(competition)
                .text("text")
                .notificationIds(java.util.Arrays.stream(notificationIds).boxed().toList())
                .build();
    }

    private void chatHasNotifications(String chatId, NotificationQueueEntity... notifications) {
        when(queueService.markAsProcessing(chatId)).thenReturn(notifications.length);
        when(queueService.getProcessingNotifications(chatId)).thenReturn(List.of(notifications));
    }

    @Test
    @DisplayName("with onlyForAdmin only the admin chat is processed")
    void onlyForAdmin_processesOnlyAdminChat() {
        config.setOnlyForAdmin(true);
        when(repository.findDistinctChatIdsByStatus(NotificationStatus.NEW)).thenReturn(List.of(USER_CHAT, ADMIN_CHAT));

        facade.processAllPendingNotifications();

        verify(queueService).markAsProcessing(ADMIN_CHAT);
        verify(queueService, never()).markAsProcessing(USER_CHAT);
    }

    @Test
    void withoutAdminRestriction_processesEveryChat() {
        config.setOnlyForAdmin(false);
        when(repository.findDistinctChatIdsByStatus(NotificationStatus.NEW)).thenReturn(List.of(USER_CHAT, ADMIN_CHAT));

        facade.processAllPendingNotifications();

        verify(queueService).markAsProcessing(ADMIN_CHAT);
        verify(queueService).markAsProcessing(USER_CHAT);
    }

    @Test
    void chatWithoutNewNotifications_isNotProcessed() {
        when(queueService.markAsProcessing(USER_CHAT)).thenReturn(0);

        facade.processChatNotifications(USER_CHAT);

        verify(queueService, never()).getProcessingNotifications(USER_CHAT);
        verify(messageBuilder, never()).buildAggregatedMessages(any());
    }

    @Test
    @DisplayName("a broken database call does not stop the scheduler thread")
    void repositoryFailure_isSwallowed() {
        when(repository.findDistinctChatIdsByStatus(NotificationStatus.NEW)).thenThrow(new IllegalStateException("db down"));

        assertThatCode(() -> facade.processAllPendingNotifications()).doesNotThrowAnyException();
    }

    @Test
    void notificationsDisappearedAfterMarking_nothingIsBuilt() {
        when(queueService.markAsProcessing(USER_CHAT)).thenReturn(2);
        when(queueService.getProcessingNotifications(USER_CHAT)).thenReturn(List.of());

        facade.processChatNotifications(USER_CHAT);

        verify(messageBuilder, never()).buildAggregatedMessages(any());
    }

    private void oneMessageIsReady() {
        var competition = createTestCompetition();
        chatHasNotifications(USER_CHAT, notification(USER_CHAT, FIRST_ID, competition));
        when(messageBuilder.buildAggregatedMessages(any())).thenReturn(List.of(message(competition, FIRST_ID)));
    }

    @Test
    @DisplayName("a message that left is marked as sent after Telegram confirmed it")
    void confirmedMessage_isMarkedAsSent() {
        oneMessageIsReady();

        facade.processChatNotifications(USER_CHAT);

        verify(queueService).markAsSent(List.of(FIRST_ID));
        verify(queueService, never()).markAsFailed(anyList(), anyString(), anyInt());
    }

    @Test
    @DisplayName("a message that Telegram did not accept goes back to the queue for another try")
    void telegramFailure_requeuesNotificationsForRetry() {
        oneMessageIsReady();
        telegramAnswers(delivery -> delivery.completeExceptionally(new RuntimeException("[500] Internal error")));

        facade.processChatNotifications(USER_CHAT);

        verify(queueService).markAsFailed(eq(List.of(FIRST_ID)), anyString(), eq(3));
        verify(queueService, never()).markAsSent(anyList());
        verify(queueService, never()).markAsError(anyList(), anyString());
    }

    @Test
    void publishFailure_requeuesNotificationsForRetry() {
        oneMessageIsReady();
        doThrow(new IllegalStateException("executor is full")).when(publisher).publishEvent(any(SendMessageEvent.class));

        facade.processChatNotifications(USER_CHAT);

        verify(queueService).markAsFailed(eq(List.of(FIRST_ID)), anyString(), eq(3));
        verify(queueService, never()).markAsSent(anyList());
    }

    @Test
    @DisplayName("no answer from Telegram in time counts as a failure of this try")
    void noAnswerInTime_requeuesNotificationsForRetry() {
        oneMessageIsReady();
        config.getAggregated().setDeliveryTimeout(Duration.ofMillis(50));
        telegramAnswers(delivery -> { });

        facade.processChatNotifications(USER_CHAT);

        verify(queueService).markAsFailed(eq(List.of(FIRST_ID)), anyString(), eq(3));
    }

    @Test
    @DisplayName("a user who blocked the bot is an error at once, there is nothing to retry")
    void blockedUser_isMarkedAsErrorWithoutRetry() {
        oneMessageIsReady();
        telegramAnswers(delivery -> delivery.completeExceptionally(new UserBlockedBotException("blocked")));

        facade.processChatNotifications(USER_CHAT);

        verify(queueService).markAsError(eq(List.of(FIRST_ID)), anyString());
        verify(queueService, never()).markAsFailed(anyList(), anyString(), anyInt());
        verify(queueService, never()).markAsSent(anyList());
    }

    @Test
    @DisplayName("the number of retries comes from the settings")
    void retryLimit_comesFromSettings() {
        oneMessageIsReady();
        config.getAggregated().setMaxRetries(5);
        telegramAnswers(delivery -> delivery.completeExceptionally(new RuntimeException("down")));

        facade.processChatNotifications(USER_CHAT);

        verify(queueService).markAsFailed(eq(List.of(FIRST_ID)), anyString(), eq(5));
    }

    @Test
    @DisplayName("the notifications are grouped by competition and every competition gets its own message")
    void severalCompetitions_areSentSeparately() {
        var firstCompetition = createTestCompetition("First");
        firstCompetition.setId(10L);
        var secondCompetition = createTestCompetition("Second");
        secondCompetition.setId(20L);
        chatHasNotifications(USER_CHAT, notification(USER_CHAT, FIRST_ID, firstCompetition),
                notification(USER_CHAT, SECOND_ID, secondCompetition));
        when(messageBuilder.buildAggregatedMessages(any())).thenReturn(
                List.of(message(firstCompetition, FIRST_ID), message(secondCompetition, SECOND_ID)));

        facade.processChatNotifications(USER_CHAT);

        verify(queueService).markAsSent(List.of(FIRST_ID));
        verify(queueService).markAsSent(List.of(SECOND_ID));
        verify(queueService, never()).markAsError(anyList(), anyString());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<java.util.Map<CompetitionEntity, List<NotificationQueueEntity>>> grouped =
                ArgumentCaptor.forClass(java.util.Map.class);
        verify(messageBuilder).buildAggregatedMessages(grouped.capture());
        assertThat(grouped.getValue()).containsOnlyKeys(firstCompetition, secondCompetition);
    }

    @Test
    void stuckNotifications_areResetToNew_andRecentOnesAreLeft() {
        var competition = createTestCompetition();
        var stuck = notification(USER_CHAT, FIRST_ID, competition);
        stuck.setCreated(LocalDateTime.now().minusMinutes(30));
        var recent = notification(USER_CHAT, SECOND_ID, competition);
        recent.setCreated(LocalDateTime.now().minusMinutes(1));
        when(repository.findByStatus(NotificationStatus.PROCESSING)).thenReturn(List.of(stuck, recent));

        facade.resetStuckNotifications(10);

        verify(queueService).resetStatus(List.of(FIRST_ID), NotificationStatus.NEW);
    }

    @Test
    void noStuckNotifications_resetsNothing() {
        when(repository.findByStatus(NotificationStatus.PROCESSING)).thenReturn(List.of());

        facade.resetStuckNotifications(10);

        verify(queueService, never()).resetStatus(anyList(), any());
    }

    @Test
    void cleanup_deletesNotificationsProcessedBeforeTheThreshold() {
        var before = LocalDateTime.now();

        facade.cleanupOldNotifications(7);

        var threshold = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(repository).deleteByProcessedAtBefore(threshold.capture());
        assertThat(threshold.getValue()).isBetween(before.minusDays(7).minusSeconds(5), LocalDateTime.now().minusDays(7));
    }
}
