package com.dp_ua.iksparser.bot.abilities.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.dba.entity.NotificationStatus;
import com.dp_ua.iksparser.dba.repo.NotificationQueueRepository;
import com.dp_ua.iksparser.dba.service.SubscriberService;

/** Status transitions of the notification queue: what is written and which calls are skipped. */
class NotificationQueueServiceStatusTest {

    private static final String CHAT_ID = "chat-1";
    private static final List<Long> IDS = List.of(1L, 2L);

    private NotificationQueueRepository repository;
    private NotificationQueueService service;

    @BeforeEach
    void setUp() {
        repository = mock(NotificationQueueRepository.class);
        service = new NotificationQueueService(repository, mock(SubscriberService.class));
    }

    @Test
    void markAsProcessing_movesNewToProcessingAndReturnsTheCount() {
        when(repository.updateStatusForChat(eq(CHAT_ID), eq(NotificationStatus.NEW),
                eq(NotificationStatus.PROCESSING), any(LocalDateTime.class))).thenReturn(3);

        assertThat(service.markAsProcessing(CHAT_ID)).isEqualTo(3);
    }

    @Test
    void getProcessingNotifications_asksForProcessingOfTheChat() {
        service.getProcessingNotifications(CHAT_ID);

        verify(repository).findByChatIdAndStatusWithDetails(CHAT_ID, NotificationStatus.PROCESSING);
    }

    @Test
    void markAsSent_writesSentStatus() {
        service.markAsSent(IDS);

        verify(repository).updateStatusBatch(eq(IDS), eq(NotificationStatus.SENT), any(LocalDateTime.class),
                any(LocalDateTime.class));
    }

    @Test
    void markAsError_writesErrorStatusWithMessage() {
        service.markAsError(IDS, "boom");

        verify(repository).updateStatusWithError(eq(IDS), eq(NotificationStatus.ERROR), any(LocalDateTime.class),
                eq("boom"), any(LocalDateTime.class));
    }

    @Test
    @org.junit.jupiter.api.DisplayName("markAsFailed first gives up the notifications without retries left, then requeues the rest")
    void markAsFailed_givesUpExhaustedFirst_thenRequeues() {
        when(repository.failExhausted(eq(IDS), eq(3), eq("boom"), any(LocalDateTime.class))).thenReturn(1);
        when(repository.requeueForRetry(eq(IDS), eq(3), eq("boom"), any(LocalDateTime.class))).thenReturn(1);

        service.markAsFailed(IDS, "boom", 3);

        var order = org.mockito.Mockito.inOrder(repository);
        order.verify(repository).failExhausted(eq(IDS), eq(3), eq("boom"), any(LocalDateTime.class));
        order.verify(repository).requeueForRetry(eq(IDS), eq(3), eq("boom"), any(LocalDateTime.class));
    }

    @Test
    void resetStatus_writesGivenStatus() {
        service.resetStatus(IDS, NotificationStatus.NEW);

        verify(repository).resetStatusBatch(eq(IDS), eq(NotificationStatus.NEW), any(LocalDateTime.class));
    }

    @Test
    @org.junit.jupiter.api.DisplayName("an empty id list never reaches the database")
    void emptyIdLists_areSkipped() {
        service.markAsSent(List.of());
        service.markAsError(List.of(), "boom");
        service.markAsFailed(List.of(), "boom", 3);
        service.resetStatus(List.of(), NotificationStatus.NEW);

        verify(repository, never()).updateStatusBatch(anyList(), any(), any(), any());
        verify(repository, never()).updateStatusWithError(anyList(), any(), any(), anyString(), any());
        verify(repository, never()).resetStatusBatch(anyList(), any(), any());
        verifyNoInteractions(repository);
    }
}
