package com.dp_ua.iksparser.bot.performer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.ApiResponse;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.exceptions.TelegramApiRequestException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.bot.event.SendMessageEvent.MsgType;
import com.dp_ua.iksparser.exception.UserBlockedBotException;

/** Sending to Telegram: which API call each event type makes and what happens when Telegram refuses. */
class SendMessagePerformerTest {

    private static final String CHAT = "100";
    private static final String BLOCKED = "[403] Forbidden: bot was blocked by the user";

    private TelegramClient client;
    private SubscribeFacade subscriptions;
    private SendMessagePerformer performer;

    @BeforeEach
    void setUp() {
        client = mock(TelegramClient.class);
        subscriptions = mock(SubscribeFacade.class);
        performer = new SendMessagePerformer(client, subscriptions);
    }

    private static SendMessage sendMessage() {
        return SendMessage.builder().chatId(CHAT).text("hello").build();
    }

    private static EditMessageText editMessage() {
        return EditMessageText.builder().chatId(CHAT).messageId(7).text("new").build();
    }

    private static SendMessageEvent event(Object message, MsgType type) {
        return new SendMessageEvent("test", message, type);
    }

    private static Message sentMessage() {
        var sent = new Message();
        sent.setMessageId(7);
        sent.setText("hello");
        return sent;
    }

    @Test
    @DisplayName("a sent message completes the delivery of the event, so the notification queue knows it left")
    void delivery_completesOnSuccess() throws Exception {
        var message = sendMessage();
        when(client.execute(message)).thenReturn(sentMessage());
        var delivery = new CompletableFuture<Void>();

        performer.onApplicationEvent(new SendMessageEvent("test", message, MsgType.SEND_MESSAGE, delivery));

        assertThat(delivery).isCompleted();
    }

    @Test
    @DisplayName("a user who blocked the bot is reported as a refusal that must not be retried")
    void delivery_failsWithUserBlockedBot_whenBlocked() throws Exception {
        var message = sendMessage();
        when(client.execute(message)).thenThrow(new TelegramApiException(BLOCKED));
        var delivery = new CompletableFuture<Void>();

        performer.onApplicationEvent(new SendMessageEvent("test", message, MsgType.SEND_MESSAGE, delivery));

        assertThat(delivery).isCompletedExceptionally();
        assertThatThrownBy(delivery::get).hasCauseInstanceOf(UserBlockedBotException.class);
    }

    @Test
    @DisplayName("the library puts the method name before the Telegram description; the block is still recognised")
    void blockedByUser_isRecognisedInTheLibraryErrorFormat() throws Exception {
        var message = sendMessage();
        var response = ApiResponse.<Boolean>builder()
                .ok(false)
                .errorCode(403)
                .errorDescription("Forbidden: bot was blocked by the user")
                .build();
        when(client.execute(message)).thenThrow(new TelegramApiRequestException("Error executing SendMessage query", response));
        var delivery = new CompletableFuture<Void>();

        performer.onApplicationEvent(new SendMessageEvent("test", message, MsgType.SEND_MESSAGE, delivery));

        assertThatThrownBy(delivery::get).hasCauseInstanceOf(UserBlockedBotException.class);
        verify(subscriptions).unsubscribe(CHAT);
    }

    @Test
    void delivery_failsWithTheTelegramError_andTheErrorIsStillRethrown() throws Exception {
        var message = sendMessage();
        when(client.execute(message)).thenThrow(new TelegramApiException("[500] Internal error"));
        var delivery = new CompletableFuture<Void>();

        assertThatThrownBy(() -> performer.onApplicationEvent(
                new SendMessageEvent("test", message, MsgType.SEND_MESSAGE, delivery)))
                .isInstanceOf(RuntimeException.class);

        assertThatThrownBy(delivery::get).hasCauseInstanceOf(TelegramApiException.class);
    }

    @Test
    void sendMessage_isExecuted() throws Exception {
        var message = sendMessage();
        when(client.execute(message)).thenReturn(sentMessage());

        performer.onApplicationEvent(event(message, MsgType.SEND_MESSAGE));

        verify(client).execute(message);
    }

    @Test
    void editMessage_isExecuted() throws Exception {
        var edit = editMessage();

        performer.onApplicationEvent(event(edit, MsgType.EDIT_MESSAGE));

        verify(client).execute(edit);
    }

    @Test
    void deleteMessage_andAnswerCallback_areExecuted() throws Exception {
        var delete = new DeleteMessage(CHAT, 7);
        var answer = new AnswerCallbackQuery("query-1");

        performer.onApplicationEvent(event(delete, MsgType.DELETE_MESSAGE));
        performer.onApplicationEvent(event(answer, MsgType.ANSWER_CALLBACK_QUERY));

        verify(client).execute(delete);
        verify(client).execute(answer);
    }

    @Test
    @DisplayName("a user who blocked the bot loses all subscriptions and the error is not rethrown")
    void blockedByUser_unsubscribesTheChat() throws Exception {
        var message = sendMessage();
        when(client.execute(message)).thenThrow(new TelegramApiException(BLOCKED));

        assertThatCode(() -> performer.onApplicationEvent(event(message, MsgType.SEND_MESSAGE)))
                .doesNotThrowAnyException();

        verify(subscriptions).unsubscribe(CHAT);
    }

    @Test
    @DisplayName("the blocking is recognised on any request that carries the chat: edit, delete, chat action")
    void blockedByUser_onRequestsOtherThanNewMessage_unsubscribesTheChat() throws Exception {
        var edit = editMessage();
        var delete = new DeleteMessage(CHAT, 7);
        var action = SendChatAction.builder().chatId(CHAT).action("typing").build();
        when(client.execute(edit)).thenThrow(new TelegramApiException(BLOCKED));
        when(client.execute(delete)).thenThrow(new TelegramApiException(BLOCKED));
        when(client.execute(action)).thenThrow(new TelegramApiException(BLOCKED));

        performer.onApplicationEvent(event(edit, MsgType.EDIT_MESSAGE));
        performer.onApplicationEvent(event(delete, MsgType.DELETE_MESSAGE));
        performer.onApplicationEvent(event(action, MsgType.CHAT_ACTION));

        verify(subscriptions, times(3)).unsubscribe(CHAT);
    }

    @Test
    @DisplayName("an answer to a button has no chat: nobody is unsubscribed, not even a null chat")
    void blockedByUser_onCallbackAnswer_unsubscribesNobody() throws Exception {
        var answer = new AnswerCallbackQuery("query-1");
        when(client.execute(answer)).thenThrow(new TelegramApiException(BLOCKED));

        assertThatCode(() -> performer.onApplicationEvent(event(answer, MsgType.ANSWER_CALLBACK_QUERY)))
                .doesNotThrowAnyException();

        verifyNoInteractions(subscriptions);
    }

    @Test
    void otherTelegramError_isRethrown_withoutUnsubscribing() throws Exception {
        var message = sendMessage();
        when(client.execute(message)).thenThrow(new TelegramApiException("[500] Internal error"));

        assertThatThrownBy(() -> performer.onApplicationEvent(event(message, MsgType.SEND_MESSAGE)))
                .isInstanceOf(RuntimeException.class).hasCauseInstanceOf(TelegramApiException.class);

        verify(subscriptions, never()).unsubscribe(any(String.class));
    }

    @Test
    void editMessageError_isRethrown() throws Exception {
        var edit = editMessage();
        when(client.execute(edit)).thenThrow(new TelegramApiException("[400] message is not modified"));

        assertThatThrownBy(() -> performer.onApplicationEvent(event(edit, MsgType.EDIT_MESSAGE)))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void unknownType_isRejected() {
        assertThatThrownBy(() -> performer.onApplicationEvent(event(sendMessage(), null)))
                .isInstanceOf(RuntimeException.class);
    }
}
