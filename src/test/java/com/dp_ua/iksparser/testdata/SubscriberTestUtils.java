package com.dp_ua.iksparser.testdata;

import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.entity.SubscriberEntity;

/** Factories of {@link SubscriberEntity} for tests. */
public final class SubscriberTestUtils {

    private SubscriberTestUtils() {
    }

    public static SubscriberEntity subscriber(String chatId, ParticipantEntity participant) {
        var subscriber = new SubscriberEntity();
        subscriber.setChatId(chatId);
        subscriber.setParticipant(participant);
        return subscriber;
    }
}
