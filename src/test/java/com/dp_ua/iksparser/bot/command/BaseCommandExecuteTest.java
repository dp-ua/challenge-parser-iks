package com.dp_ua.iksparser.bot.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.NotImplementedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import com.dp_ua.iksparser.bot.abilities.response.ResponseContainer;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentFactory;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentGenerator;
import com.dp_ua.iksparser.bot.abilities.response.ResponseType;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.bot.event.SendMessageEvent.MsgType;
import com.dp_ua.iksparser.bot.message.Message;
import com.dp_ua.iksparser.bot.message.SelfMessage;

/** The common flow of every command: answer the callback, run the command. */
class BaseCommandExecuteTest {

    private static final String CHAT = "100";
    private static final String ANSWER_TEXT = "Done";
    private static final String NOT_IMPLEMENTED_TEXT = "Not implemented yet";

    private final List<String> calls = new ArrayList<>();
    private ApplicationEventPublisher publisher;
    private RuntimeException performFailure;
    private BaseCommand command;

    @BeforeEach
    void setUp() {
        publisher = mock(ApplicationEventPublisher.class);
        var contentFactory = mock(ResponseContentFactory.class);
        var generator = mock(ResponseContentGenerator.class);
        when(contentFactory.getContentForResponse(ResponseType.NOT_IMPLEMENTED)).thenReturn(generator);
        when(generator.getContainer()).thenReturn(new ResponseContainer(NOT_IMPLEMENTED_TEXT, null));

        command = new BaseCommand() {
            @Override
            public String command() {
                return "test";
            }

            @Override
            protected String getTextForCallBackAnswer(Message message) {
                return ANSWER_TEXT;
            }

            @Override
            protected void perform(Message message) {
                calls.add("perform");
                if (performFailure != null) {
                    throw performFailure;
                }
            }
        };
        command.publisher = publisher;
        command.responseContentFactory = contentFactory;
    }

    private static Message message(String text, boolean callback) {
        var message = mock(Message.class);
        when(message.getChatId()).thenReturn(CHAT);
        when(message.getMessageText()).thenReturn(text);
        when(message.hasCallbackQuery()).thenReturn(callback);
        when(message.getCallBackQueryId()).thenReturn("query-1");
        return message;
    }

    private List<SendMessageEvent> publishedEvents() {
        var captor = ArgumentCaptor.forClass(SendMessageEvent.class);
        verify(publisher, org.mockito.Mockito.atLeast(0)).publishEvent(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void plainCommand_isPerformed() {
        command.execute(message("/test", false));

        assertThat(calls).containsExactly("perform");
        assertThat(publishedEvents()).isEmpty();
    }

    @Test
    @DisplayName("a button press is answered with the text of the command before it is performed")
    void callbackMessage_isAnsweredWithTextOfTheCommand() {
        command.execute(message("/test", true));

        var events = publishedEvents();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getMsgType()).isEqualTo(MsgType.ANSWER_CALLBACK_QUERY);
        var answer = (AnswerCallbackQuery) events.get(0).getMessage();
        assertThat(answer.getCallbackQueryId()).isEqualTo("query-1");
        assertThat(answer.getText()).isEqualTo(ANSWER_TEXT);
        assertThat(calls).containsExactly("perform");
    }

    @Test
    void selfMessage_isNotAnsweredAsCallback() {
        var self = new SelfMessage();
        self.setChatId(CHAT);
        self.setMessageText("/test");

        command.execute(self);

        assertThat(publishedEvents()).isEmpty();
        assertThat(calls).containsExactly("perform");
    }

    @Test
    @DisplayName("a command that is not implemented tells the user and does not fail")
    void notImplemented_informsTheUser() {
        performFailure = new NotImplementedException("later");

        command.execute(message("/test", false));

        var events = publishedEvents();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getMsgType()).isEqualTo(MsgType.SEND_MESSAGE);
        var sent = (SendMessage) events.get(0).getMessage();
        assertThat(sent.getChatId()).isEqualTo(CHAT);
        assertThat(sent.getText()).isEqualTo(NOT_IMPLEMENTED_TEXT);
    }

    @Test
    void otherFailure_isRethrownAsRuntimeException() {
        performFailure = new IllegalStateException("boom");

        assertThatThrownBy(() -> command.execute(message("/test", false)))
                .isInstanceOf(RuntimeException.class).hasRootCauseMessage("boom");
    }
}
