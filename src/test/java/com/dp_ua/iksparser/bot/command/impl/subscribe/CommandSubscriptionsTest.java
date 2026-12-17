package com.dp_ua.iksparser.bot.command.impl.subscribe;

import static com.dp_ua.iksparser.bot.command.BaseCommand.DEFAULT_NO_PAGE_ARGUMENT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.EDIT_MESSAGE_ID;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.service.JsonReader;

@ExtendWith(MockitoExtension.class)
class CommandSubscriptionsTest {

    @Mock
    private SubscribeFacade subscribeFacade;
    @Spy
    private JsonReader jsonReader = new JsonReader();
    @InjectMocks
    private CommandSubscriptions subscriptions;
    @InjectMocks
    private CommandSubscriptionsList subscriptionsList;

    @Test
    void subscriptionsScreenGetsTheNumericArgument() {
        subscriptions.perform(message("/subscriptions 5"));

        verify(subscribeFacade).showSubscriptions(CHAT, 5, EDIT_MESSAGE_ID);
    }

    @Test
    void subscriptionsScreenWithoutArgumentGetsTheDefaultMarker() {
        subscriptions.perform(message("/subscriptions"));

        verify(subscribeFacade).showSubscriptions(CHAT, DEFAULT_NO_PAGE_ARGUMENT, EDIT_MESSAGE_ID);
    }

    @Test
    void subscriptionsCommandIsInTheMenu() {
        assertThat(subscriptions.isNeedToAddToMenu()).isTrue();
        assertThat(subscriptions.description()).isNotBlank();
    }

    @Test
    void listShowsThePageFromTheCallback() {
        subscriptionsList.perform(message(CommandSubscriptionsList.getCallBackCommand(3)));

        verify(subscribeFacade).showSubscriptionsList(CHAT, 3, EDIT_MESSAGE_ID);
    }

    @Test
    void listWithoutPageStartsFromTheFirstPage() {
        subscriptionsList.perform(message("/subscriptionslist"));

        verify(subscribeFacade).showSubscriptionsList(CHAT, 0, EDIT_MESSAGE_ID);
    }

    @Test
    void listWithBrokenPageStartsFromTheFirstPage() {
        subscriptionsList.perform(message("/subscriptionslist {\"pg\":\"abc\"}"));

        verify(subscribeFacade).showSubscriptionsList(CHAT, 0, EDIT_MESSAGE_ID);
    }
}
