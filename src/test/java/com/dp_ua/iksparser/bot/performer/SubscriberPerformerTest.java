package com.dp_ua.iksparser.bot.performer;

import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatLine;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.bot.abilities.notification.NotificationQueueService;
import com.dp_ua.iksparser.bot.abilities.notification.QueueingResult;
import com.dp_ua.iksparser.bot.event.SubscribeEvent;
import com.dp_ua.iksparser.configuration.NotificationConfigProperties;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

class SubscriberPerformerTest {

    private final ParticipantEntity ivan = participant("Ivan", "Petrenko");
    private final ParticipantEntity petro = participant("Petro", "Ivanenko");
    private final Map<ParticipantEntity, List<HeatLineEntity>> participations =
            Map.of(ivan, List.of(heatLine(ivan, 1)), petro, List.of(heatLine(petro, 2)));

    private NotificationQueueService queueService;
    private NotificationConfigProperties config;
    private SubscriberPerformer performer;

    @BeforeEach
    void setUp() {
        queueService = mock(NotificationQueueService.class);
        config = mock(NotificationConfigProperties.class);
        performer = new SubscriberPerformer(queueService, config);
    }

    private SubscribeEvent event() {
        return new SubscribeEvent(this, participations);
    }

    @Test
    @DisplayName("all participations go into the queue with one call")
    void enabled_queuesAllParticipationsAtOnce() {
        when(config.isAggregatedEnabled()).thenReturn(true);
        when(queueService.saveNotificationsToQueue(participations)).thenReturn(new QueueingResult(1, 2));

        performer.onApplicationEvent(event());

        verify(queueService).saveNotificationsToQueue(participations);
    }

    @Test
    void disabled_doesNothing() {
        when(config.isAggregatedEnabled()).thenReturn(false);

        performer.onApplicationEvent(event());

        verify(queueService, never()).saveNotificationsToQueue(any());
    }

    @Test
    @DisplayName("a failure of the queue must not break the competition update that published the event")
    void queueFailure_doesNotReachThePublisher() {
        when(config.isAggregatedEnabled()).thenReturn(true);
        when(queueService.saveNotificationsToQueue(participations)).thenThrow(new IllegalStateException("db is down"));

        assertThatCode(() -> performer.onApplicationEvent(event())).doesNotThrowAnyException();
    }
}
