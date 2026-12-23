package com.dp_ua.iksparser.bot.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.telegram.telegrambots.longpolling.BotSession;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import com.dp_ua.iksparser.bot.Bot;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.configuration.TelegramBotProperties;

@ExtendWith(MockitoExtension.class)
class BotControllerTest {

    private static final String ADMIN = "1";
    private static final String TOKEN = "1234567890:token";

    @Mock
    private ApplicationEventPublisher publisher;
    @Mock
    private Bot bot;
    @Mock
    private TelegramBotsLongPollingApplication botsApplication;
    private TelegramBotProperties properties;
    private BotController controller;

    @BeforeEach
    void setUp() {
        properties = new TelegramBotProperties();
        properties.setAdminId(ADMIN);
        properties.setToken(TOKEN);
        properties.setReconnectTimeout(1L);
        controller = new BotController(publisher, bot, botsApplication, properties);
    }

    private SendMessage publishedMessage() {
        var captor = ArgumentCaptor.forClass(SendMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        return (SendMessage) captor.getValue().getMessage();
    }

    @Test
    void messageToUserIsPublishedAsSendMessage() {
        controller.sendMessageToUser("55", "hello");

        var message = publishedMessage();
        assertThat(message.getChatId()).isEqualTo("55");
        assertThat(message.getText()).isEqualTo("hello");
    }

    @Test
    void messageToAdminGoesToTheAdminChat() {
        controller.sendMessageToAdmin("alarm");

        assertThat(publishedMessage().getChatId()).isEqualTo(ADMIN);
    }

    @Test
    void successfulConnectReturnsTheSessionAndTellsTheAdmin() throws TelegramApiException {
        var session = mock(BotSession.class);
        when(botsApplication.registerBot(TOKEN, bot)).thenReturn(session);

        assertThat(controller.botConnect()).isSameAs(session);

        assertThat(publishedMessage().getText()).contains("TelegramAPI started");
    }

    @Test
    void failedConnectIsRetriedAfterThePause() throws TelegramApiException {
        when(botsApplication.registerBot(TOKEN, bot))
                .thenThrow(new TelegramApiException("no network"))
                .thenReturn(mock(BotSession.class));

        controller.botConnect();

        verify(botsApplication, times(2)).registerBot(TOKEN, bot);
    }
}
