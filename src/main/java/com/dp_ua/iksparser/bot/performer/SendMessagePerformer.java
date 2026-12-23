package com.dp_ua.iksparser.bot.performer;

import java.io.Serializable;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.commands.SetMyCommands;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.bot.event.SendMessageEvent.MsgType;
import com.dp_ua.iksparser.exception.UserBlockedBotException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@RequiredArgsConstructor
public class SendMessagePerformer implements ApplicationListener<SendMessageEvent> {

    private static final String BOT_BLOCKED = "[403] Forbidden: bot was blocked by the user";

    private final TelegramClient client;
    private final SubscribeFacade subscriptions;

    /**
     * Sends the request to Telegram. The outcome is reported through {@link SendMessageEvent#getDelivery()}: the
     * notification queue waits for it to decide between "sent" and "try again". A user who blocked the bot is not an
     * error to rethrow: the chat is unsubscribed and the delivery fails with {@link UserBlockedBotException}.
     */
    @Override
    @Async
    public void onApplicationEvent(SendMessageEvent event) {
        log.info("OUT type={}", event.getMsgType());
        log.debug("SendMessageEvent. Type: {}, Message:{}",
                event.getMsgType(),
                event.getMessage().toString().replace("\n", " "));
        try {
            send(event);
        } catch (UserBlockedBotException e) {
            reportFailure(event, e);
            return;
        } catch (RuntimeException e) {
            reportFailure(event, e);
            throw e;
        }
        if (Objects.nonNull(event.getDelivery())) {
            event.getDelivery().complete(null);
        }
    }

    private void send(SendMessageEvent event) {
        var call = toCall(event);
        Serializable result;
        try {
            result = call.request().send();
        } catch (TelegramApiException e) {
            throw refusal(call.chatId(), e);
        }
        if (event.getMsgType() == MsgType.SEND_MESSAGE && result instanceof Message sent) {
            log.info("Message sent. id:{},chatId:{}", sent.getMessageId(), call.chatId());
            log.debug("Sent text: {}", Objects.toString(sent.getText(), "").replace("\n", " "));
        }
    }

    /** Telegram refused the request: a blocked bot is an expected outcome, everything else is an error. */
    private RuntimeException refusal(String chatId, TelegramApiException e) {
        // the library prefixes the Telegram description with the failed method, so the text is matched by a part
        if (StringUtils.contains(e.getMessage(), BOT_BLOCKED)) {
            log.info("User blocked bot. ChatId: {}", chatId);
            if (Objects.nonNull(chatId)) {
                subscriptions.unsubscribe(chatId);
            }
            return new UserBlockedBotException(e.getMessage());
        }
        log.error("TelegramApiException: {}", e.getMessage());
        return new RuntimeException(e);
    }

    private static void reportFailure(SendMessageEvent event, RuntimeException failure) {
        if (Objects.nonNull(event.getDelivery())) {
            // the caller sees the Telegram error itself, not the wrapper
            event.getDelivery().completeExceptionally(
                    failure.getCause() instanceof TelegramApiException ? failure.getCause() : failure);
        }
    }

    /** Turns the event into the Telegram call and the chat it goes to, with one look at the type of the event. */
    private TelegramCall toCall(SendMessageEvent event) {
        var request = event.getMessage();
        return switch (event.getMsgType()) {
            case SEND_MESSAGE -> {
                var message = (SendMessage) request;
                yield call(message.getChatId(), message);
            }
            case EDIT_MESSAGE -> {
                var message = (EditMessageText) request;
                yield call(message.getChatId(), message);
            }
            case DELETE_MESSAGE -> {
                var message = (DeleteMessage) request;
                yield call(message.getChatId(), message);
            }
            case CHAT_ACTION -> {
                var message = (SendChatAction) request;
                yield call(message.getChatId(), message);
            }
            // these requests carry no chat
            case ANSWER_CALLBACK_QUERY -> call(null, (AnswerCallbackQuery) request);
            case SET_MY_COMMANDS -> call(null, (SetMyCommands) request);
        };
    }

    private <T extends Serializable> TelegramCall call(String chatId, BotApiMethod<T> method) {
        return new TelegramCall(chatId, () -> client.execute(method));
    }

    @FunctionalInterface
    private interface TelegramRequest {
        Serializable send() throws TelegramApiException;
    }

    /** What to send and to which chat; the chat is null for requests that do not belong to one. */
    private record TelegramCall(String chatId, TelegramRequest request) {
    }

}
