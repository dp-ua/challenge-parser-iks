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
import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.event.SubscribeEvent;
import com.dp_ua.iksparser.configuration.NotificationConfigProperties;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

class SubscriberPerformerTest {

    private final ParticipantEntity ivan = participant("Ivan", "Petrenko");
    private final ParticipantEntity petro = participant("Petro", "Ivanenko");
    private final Map<ParticipantEntity, List<HeatLineEntity>> participations =
            Map.of(ivan, List.of(heatLine(ivan, 1)), petro, List.of(heatLine(petro, 2)));

    private SubscribeFacade subscribeFacade;
    private NotificationQueueService queueService;
    private NotificationConfigProperties config;
    private SubscriberPerformer performer;

    @BeforeEach
    void setUp() {
        subscribeFacade = mock(SubscribeFacade.class);
        queueService = mock(NotificationQueueService.class);
        config = mock(NotificationConfigProperties.class);
        performer = new SubscriberPerformer(subscribeFacade, queueService, config);
    }

    private void modes(boolean legacy, boolean aggregated) {
        when(config.isLegacyEnabled()).thenReturn(legacy);
        when(config.isAggregatedEnabled()).thenReturn(aggregated);
    }

    private SubscribeEvent event() {
        return new SubscribeEvent(this, participations);
    }

    @Test
    @DisplayName("aggregated mode puts all participations into the queue with one call")
    void aggregatedMode_queuesAllParticipationsAtOnce() {
        modes(false, true);
        when(queueService.saveNotificationsToQueue(participations)).thenReturn(new QueueingResult(1, 2));

        performer.onApplicationEvent(event());

        verify(queueService).saveNotificationsToQueue(participations);
        verify(subscribeFacade, never()).operateParticipantWithHeatlines(any(), any());
    }

    @Test
    void legacyMode_informsEveryParticipantAndDoesNotQueue() {
        modes(true, false);

        performer.onApplicationEvent(event());

        participations.forEach((participant, heatLines) ->
                verify(subscribeFacade).operateParticipantWithHeatlines(participant, heatLines));
        verify(queueService, never()).saveNotificationsToQueue(any());
    }

    @Test
    void bothModes_doBoth() {
        modes(true, true);
        when(queueService.saveNotificationsToQueue(participations)).thenReturn(new QueueingResult(0, 0));

        performer.onApplicationEvent(event());

        verify(subscribeFacade).operateParticipantWithHeatlines(ivan, participations.get(ivan));
        verify(queueService).saveNotificationsToQueue(participations);
    }

    @Test
    void bothModesDisabled_doNothing() {
        modes(false, false);

        performer.onApplicationEvent(event());

        verify(subscribeFacade, never()).operateParticipantWithHeatlines(any(), any());
        verify(queueService, never()).saveNotificationsToQueue(any());
    }

    @Test
    @DisplayName("a failure of the queue must not break the competition update that published the event")
    void queueFailure_doesNotReachThePublisher() {
        modes(false, true);
        when(queueService.saveNotificationsToQueue(participations)).thenThrow(new IllegalStateException("db is down"));

        assertThatCode(() -> performer.onApplicationEvent(event())).doesNotThrowAnyException();
    }
}
