package com.dp_ua.iksparser.bot.performer;

import java.util.List;
import java.util.Map;

import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

import com.dp_ua.iksparser.bot.abilities.notification.NotificationQueueService;
import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.event.SubscribeEvent;
import com.dp_ua.iksparser.configuration.NotificationConfigProperties;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@RequiredArgsConstructor
public class SubscriberPerformer implements ApplicationListener<SubscribeEvent> {

    private final SubscribeFacade subscribeFacade;
    private final NotificationQueueService notificationQueueService;
    private final NotificationConfigProperties notificationConfig;

    /**
     * The event is published synchronously from the competition update, whose data is already saved, so a failure
     * here is logged and does not fail the update. There is no transaction around the listener: the queue service
     * has its own.
     */
    @Override
    public void onApplicationEvent(SubscribeEvent event) {
        var participations = event.getParticipations();
        log.info("SubscriberPerformer.onApplicationEvent:{}, participants:{}", event, participations.size());

        if (notificationConfig.isLegacyEnabled()) {
            participations.forEach(subscribeFacade::operateParticipantWithHeatlines);
        }

        if (notificationConfig.isAggregatedEnabled()) {
            queueNotifications(participations);
        }
    }

    private void queueNotifications(Map<ParticipantEntity, List<HeatLineEntity>> participations) {
        try {
            var result = notificationQueueService.saveNotificationsToQueue(participations);
            log.info("Notification queue: participants {}, with subscribers {}, notifications queued {}",
                    participations.size(), result.participantsWithSubscribers(), result.notifications());
        } catch (Exception e) {
            log.error("Notifications for {} participants are lost, the queue failed: {}: {}",
                    participations.size(), e.getClass().getSimpleName(), e.getMessage(), e);
        }
    }

}
