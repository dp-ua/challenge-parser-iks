package com.dp_ua.iksparser.bot.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;

import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.bot.message.Message;
import com.dp_ua.iksparser.configuration.TelegramBotProperties;

class AdminAccessCommandTest {

    private static final String ADMIN = "1";
    private static final String USER = "2";

    private final List<String> performed = new ArrayList<>();
    private ApplicationEventPublisher publisher;
    private AdminAccessCommand command;

    @BeforeEach
    void setUp() {
        publisher = mock(ApplicationEventPublisher.class);
        var properties = mock(TelegramBotProperties.class);
        when(properties.isAdmin(ADMIN)).thenReturn(true);

        command = new AdminAccessCommand() {
            @Override
            public String command() {
                return "admin";
            }

            @Override
            protected String getTextForCallBackAnswer(Message message) {
                return "";
            }

            @Override
            protected void perform(Message message) {
                performed.add(message.getChatId());
            }
        };
        command.publisher = publisher;
        command.botProperties = properties;
        command.actionController = mock(com.dp_ua.iksparser.bot.abilities.action.ActionController.class);
    }

    private static Message message(String chatId, boolean callback) {
        var message = mock(Message.class);
        when(message.getChatId()).thenReturn(chatId);
        when(message.getMessageText()).thenReturn("/admin");
        when(message.hasCallbackQuery()).thenReturn(callback);
        when(message.getCallBackQueryId()).thenReturn("query-1");
        return message;
    }

    @Test
    void admin_isPerformed() {
        command.execute(message(ADMIN, false));

        assertThat(performed).containsExactly(ADMIN);
    }

    @Test
    void notAdmin_isDenied_andNothingIsPerformed() {
        command.execute(message(USER, false));

        assertThat(performed).isEmpty();
    }

    @Test
    void notAdmin_pressingAButton_getsAccessDeniedAnswer() {
        command.execute(message(USER, true));

        var captor = ArgumentCaptor.forClass(SendMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        var answer = (AnswerCallbackQuery) captor.getValue().getMessage();
        assertThat(answer.getText()).contains("Access denied");
        assertThat(performed).isEmpty();
    }

    @Test
    void messageWithoutChatId_isDenied() {
        command.execute(message(null, false));

        assertThat(performed).isEmpty();
    }
}
