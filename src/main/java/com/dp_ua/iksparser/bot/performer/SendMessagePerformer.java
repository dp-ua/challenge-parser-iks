package com.dp_ua.iksparser.bot.performer;

import java.util.Objects;

import org.springframework.context.ApplicationListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.commands.SetMyCommands;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import com.dp_ua.iksparser.bot.Bot;
import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@RequiredArgsConstructor
public class SendMessagePerformer implements ApplicationListener<SendMessageEvent> {

    private final Bot bot;
    private static final String BOT_BLOCKED = "[403] Forbidden: bot was blocked by the user";

    private final SubscribeFacade subscriptions;

    /** The chat of a request, or null for requests that do not carry it (answer to a button, bot commands). */
    private static String chatIdOf(Object request) {
        if (request instanceof SendMessage message) {
            return message.getChatId();
        }
        if (request instanceof EditMessageText message) {
            return message.getChatId();
        }
        if (request instanceof DeleteMessage message) {
            return message.getChatId();
        }
        if (request instanceof SendChatAction message) {
            return message.getChatId();
        }
        return null;
    }

    @Override
    @Async
    public void onApplicationEvent(SendMessageEvent event) {
        log.info("OUT type={}", event.getMsgType());
        log.debug("SendMessageEvent. Type: {}, Message:{}",
                event.getMsgType(),
                event.getMessage().toString().replace("\n", " "));
        Message result = null;
        var chatId = chatIdOf(event.getMessage());
        try {
            switch (event.getMsgType()) {
                case SEND_MESSAGE:
                    result = bot.execute((SendMessage) event.getMessage());
                    break;
                case EDIT_MESSAGE:
                    bot.execute((EditMessageText) event.getMessage());
                    break;
                case CHAT_ACTION:
                    bot.execute((SendChatAction) event.getMessage());
                    break;
                case ANSWER_CALLBACK_QUERY:
                    bot.execute((AnswerCallbackQuery) event.getMessage());
                    break;
                case DELETE_MESSAGE:
                    bot.execute((DeleteMessage) event.getMessage());
                    break;
                case SET_MY_COMMANDS:
                    bot.execute((SetMyCommands) event.getMessage());
                    break;
                default:
                    throw new IllegalArgumentException("Unknown msgType: " + event.getMsgType());
            }
        } catch (TelegramApiException e) {
            if (BOT_BLOCKED.equals(e.getMessage())) {
                log.info("User blocked bot. ChatId: {}", chatId);
                if (Objects.nonNull(chatId)) {
                    subscriptions.unsubscribe(chatId);
                }
                return;
            }
            log.error("TelegramApiException: {}", e.getMessage());
            throw new RuntimeException(e);
        }
        if (result != null) {
            log.info("Message sent. id:{},chatId:{}", result.getMessageId(), chatId);
            log.debug("Sent text: {}", result.getText().replace("\n", " "));
            // todo тут можно фиксировать результаты отправки сообщений
            /*   возможно необходимо будет сохранять айди сообщений для последующего удаления/редактирования
             */
        }
    }

}
