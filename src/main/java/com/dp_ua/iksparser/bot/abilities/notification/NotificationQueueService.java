package com.dp_ua.iksparser.bot.abilities.notification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.NotificationQueueEntity;
import com.dp_ua.iksparser.dba.entity.NotificationStatus;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.repo.NotificationQueueRepository;
import com.dp_ua.iksparser.dba.service.SubscriberService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationQueueService {

    private final NotificationQueueRepository notificationQueueRepository;
    private final SubscriberService subscriberService;

    /**
     * Queues one notification per subscriber and heat line of every participant. Subscribers are loaded with one
     * request and the records are saved in one batch: a competition brings hundreds of participants.
     */
    @Transactional
    public QueueingResult saveNotificationsToQueue(Map<ParticipantEntity, List<HeatLineEntity>> participations) {
        if (participations.isEmpty()) {
            return new QueueingResult(0, 0);
        }
        var subscribers = subscriberService.findAllByParticipants(participations.keySet());

        var notifications = new ArrayList<NotificationQueueEntity>();
        var participantsWithSubscribers = 0;
        for (var participation : participations.entrySet()) {
            var participant = participation.getKey();
            var heatLines = participation.getValue();
            var participantSubscribers = subscribers.getOrDefault(participant, List.of());
            if (participantSubscribers.isEmpty() || heatLines.isEmpty()) {
                log.debug("Participant '{}': {} heat lines, {} subscribers, nothing to queue",
                        participant.getId(), heatLines.size(), participantSubscribers.size());
                continue;
            }
            participantsWithSubscribers++;
            participantSubscribers.forEach(subscriber -> heatLines.forEach(heatLine ->
                    notifications.add(NotificationQueueEntity.builder()
                            .chatId(subscriber.getChatId())
                            .participant(participant)
                            .heatLine(heatLine)
                            .build())));
        }

        if (!notifications.isEmpty()) {
            notificationQueueRepository.saveAll(notifications);
        }
        return new QueueingResult(participantsWithSubscribers, notifications.size());
    }

    @Transactional
    public int markAsProcessing(String chatId) {
        var updatedCount = notificationQueueRepository.updateStatusForChat(
                chatId,
                NotificationStatus.NEW,
                NotificationStatus.PROCESSING,
                LocalDateTime.now()
        );
        log.debug("Marked {} notifications as PROCESSING for chatId '{}'", updatedCount, chatId);
        return updatedCount;
    }

    @Transactional(readOnly = true)
    public List<NotificationQueueEntity> getProcessingNotifications(String chatId) {
        return notificationQueueRepository.findByChatIdAndStatusWithDetails(
                chatId,
                NotificationStatus.PROCESSING
        );
    }

    @Transactional
    public void markAsSent(List<Long> notificationIds) {
        if (notificationIds.isEmpty()) return;

        var now = LocalDateTime.now();
        var updatedCount = notificationQueueRepository.updateStatusBatch(
                notificationIds,
                NotificationStatus.SENT,
                now,
                now
        );
        log.info("Marked {} notifications as SENT", updatedCount);
    }

    @Transactional
    public void markAsError(List<Long> notificationIds, String errorMessage) {
        if (notificationIds.isEmpty()) return;

        var now = LocalDateTime.now();
        var updatedCount = notificationQueueRepository.updateStatusWithError(
                notificationIds,
                NotificationStatus.ERROR,
                now,
                errorMessage,
                now
        );
        log.warn("Marked {} notifications as ERROR: {}", updatedCount, errorMessage);
    }

    @Transactional
    public void resetStatus(List<Long> notificationIds, NotificationStatus newStatus) {
        if (notificationIds.isEmpty()) return;

        var updatedCount = notificationQueueRepository.resetStatusBatch(
                notificationIds,
                newStatus,
                LocalDateTime.now()
        );
        log.info("Reset {} notifications to status {}", updatedCount, newStatus);
    }

}
