package com.dp_ua.iksparser.bot.abilities.notification;

import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatLine;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.NotificationQueueEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.entity.SubscriberEntity;
import com.dp_ua.iksparser.dba.repo.NotificationQueueRepository;
import com.dp_ua.iksparser.dba.service.SubscriberService;

class NotificationQueueServiceTest {

    private static final String CHAT_1 = "123456";
    private static final String CHAT_2 = "789012";

    private final ParticipantEntity ivan = participant("Ivan", "Petrenko");
    private final ParticipantEntity petro = participant("Petro", "Ivanenko");

    private NotificationQueueRepository repo;
    private SubscriberService subscriberService;
    private NotificationQueueService service;

    @BeforeEach
    void setUp() {
        repo = mock(NotificationQueueRepository.class);
        subscriberService = mock(SubscriberService.class);
        service = new NotificationQueueService(repo, subscriberService);
    }

    private static SubscriberEntity subscriber(String chatId, ParticipantEntity participant) {
        var subscriber = new SubscriberEntity();
        subscriber.setChatId(chatId);
        subscriber.setParticipant(participant);
        return subscriber;
    }

    private void subscribersAre(Map<ParticipantEntity, List<SubscriberEntity>> subscribers) {
        when(subscriberService.findAllByParticipants(anyCollection())).thenReturn(subscribers);
    }

    private static NotificationQueueEntity notification(String chatId, ParticipantEntity participant,
                                                        HeatLineEntity heatLine) {
        return NotificationQueueEntity.builder().chatId(chatId).participant(participant).heatLine(heatLine).build();
    }

    @SuppressWarnings("unchecked")
    private List<NotificationQueueEntity> savedNotifications() {
        var captor = ArgumentCaptor.forClass(List.class);
        verify(repo).saveAll(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("one notification per subscriber and heat line, saved with a single saveAll")
    void queuesEveryCombinationOfSubscriberAndHeatLine() {
        var first = heatLine(ivan, 1);
        var second = heatLine(ivan, 2);
        subscribersAre(Map.of(ivan, List.of(subscriber(CHAT_1, ivan), subscriber(CHAT_2, ivan))));

        var result = service.saveNotificationsToQueue(Map.of(ivan, List.of(first, second)));

        assertThat(savedNotifications()).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(
                notification(CHAT_1, ivan, first), notification(CHAT_1, ivan, second),
                notification(CHAT_2, ivan, first), notification(CHAT_2, ivan, second));
        assertThat(result).isEqualTo(new QueueingResult(1, 4));
    }

    @Test
    @DisplayName("subscribers of all participants are loaded by one request")
    void loadsSubscribersOfAllParticipantsAtOnce() {
        var ivanLine = heatLine(ivan, 1);
        var petroLine = heatLine(petro, 2);
        subscribersAre(Map.of(petro, List.of(subscriber(CHAT_1, petro))));

        var result = service.saveNotificationsToQueue(Map.of(ivan, List.of(ivanLine), petro, List.of(petroLine)));

        verify(subscriberService).findAllByParticipants(anyCollection());
        assertThat(savedNotifications()).usingRecursiveFieldByFieldElementComparator()
                .containsExactly(notification(CHAT_1, petro, petroLine));
        assertThat(result).isEqualTo(new QueueingResult(1, 1));
    }

    @Test
    void withoutSubscribers_nothingIsSaved() {
        subscribersAre(Map.of());

        var result = service.saveNotificationsToQueue(Map.of(ivan, List.of(heatLine(ivan, 1))));

        verify(repo, never()).saveAll(anyList());
        assertThat(result).isEqualTo(new QueueingResult(0, 0));
    }

    @Test
    void participantWithoutHeatLines_isSkipped() {
        subscribersAre(Map.of(ivan, List.of(subscriber(CHAT_1, ivan))));

        var result = service.saveNotificationsToQueue(Map.of(ivan, List.of()));

        verify(repo, never()).saveAll(anyList());
        assertThat(result).isEqualTo(new QueueingResult(0, 0));
    }

    @Test
    void emptyParticipations_doNotTouchDatabase() {
        var result = service.saveNotificationsToQueue(Map.of());

        verify(subscriberService, never()).findAllByParticipants(anyCollection());
        verify(repo, never()).saveAll(anyList());
        assertThat(result).isEqualTo(new QueueingResult(0, 0));
    }
}
