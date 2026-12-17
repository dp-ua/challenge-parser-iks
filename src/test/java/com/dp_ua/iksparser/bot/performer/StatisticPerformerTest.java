package com.dp_ua.iksparser.bot.performer;

import static com.dp_ua.iksparser.bot.message.SelfMessage.SELF_USER_NAME;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.controller.BotController;
import com.dp_ua.iksparser.bot.event.GetMessageEvent;
import com.dp_ua.iksparser.bot.message.Message;
import com.dp_ua.iksparser.dba.service.StatisticService;

@ExtendWith(MockitoExtension.class)
class StatisticPerformerTest {

    private static final String CHAT = "100";
    private static final String USER = "Ivan Petrenko[@ivan]";
    private static final String TEXT = "/menu";

    @Mock
    private StatisticService service;
    @Mock
    private SubscribeFacade subscribeFacade;
    @Mock
    private BotController bot;
    @Mock
    private Message message;
    @InjectMocks
    private StatisticPerformer performer;

    private void receive(String userName) {
        when(message.getChatId()).thenReturn(CHAT);
        when(message.getUserName()).thenReturn(userName);
        performer.onApplicationEvent(new GetMessageEvent(this, message));
    }

    @Test
    void messagesOfTheBotItselfAreNotCounted() {
        receive(SELF_USER_NAME);

        verifyNoInteractions(service, subscribeFacade, bot);
    }

    @Test
    void userWhoBlockedTheBotIsReportedToAdminAndUnsubscribed() {
        when(message.kickBot()).thenReturn(true);

        receive(USER);

        verify(bot).sendMessageToAdmin("User kick bot: 100, {" + USER + "}");
        verify(subscribeFacade).unsubscribe(CHAT);
        verifyNoInteractions(service);
    }

    @Test
    void firstMessageOfAUserIsReportedToAdminAndSaved() {
        when(message.getMessageText()).thenReturn(TEXT);
        when(service.getCount(CHAT)).thenReturn(0L);

        receive(USER);

        verify(bot).sendMessageToAdmin("New user:{100, " + USER + "}");
        verify(service).save(CHAT, USER, TEXT);
    }

    @Test
    void knownUserIsOnlySaved() {
        when(message.getMessageText()).thenReturn(TEXT);
        when(service.getCount(CHAT)).thenReturn(3L);

        receive(USER);

        verify(service).save(CHAT, USER, TEXT);
        verifyNoInteractions(bot);
    }
}
