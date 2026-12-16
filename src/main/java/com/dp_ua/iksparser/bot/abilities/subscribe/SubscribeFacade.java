package com.dp_ua.iksparser.bot.abilities.subscribe;

import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

public interface SubscribeFacade {
    boolean isSubscribed(String chatId, ParticipantEntity participant);

    void subscribe(String chatId, ParticipantEntity participant);

    void unsubscribe(String chatId);

    void unsubscribe(String chatId, ParticipantEntity participant);

    void showSubscriptions(String chatId, long commandArgument, Integer editMessageId);

    void showSubscriptionsList(String chatId, int page, Integer editMessageId);

    String getInfoAboutSubscribes(String chatId);
}
