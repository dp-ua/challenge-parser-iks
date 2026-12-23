package com.dp_ua.iksparser.bot.controller;

import static com.dp_ua.iksparser.service.MessageCreator.SERVICE;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.longpolling.BotSession;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import com.dp_ua.iksparser.bot.Bot;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.configuration.TelegramBotProperties;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@RequiredArgsConstructor
public class BotController implements ControllerService {

    private final ApplicationEventPublisher publisher;
    private final Bot bot;
    private final TelegramBotsLongPollingApplication botsApplication;
    private final TelegramBotProperties botProperties;

    /**
     * Registers the bot for long polling and retries after {@code reconnectTimeout} until Telegram accepts it.
     *
     * @return the session, or null when the thread was interrupted while waiting
     */
    public BotSession botConnect() {
        while (true) {
            try {
                var botSession = botsApplication.registerBot(botProperties.getToken(), bot);
                log.info("TelegramAPI started. Look for messages");
                sendMessageToAdmin("TelegramAPI started. Look for messages");
                return botSession;
            } catch (TelegramApiException e) {
                log.error("Cant Connect. Pause {}sec and I'll try again. Error: {}", getTimeInSec(), e.getMessage());
                try {
                    Thread.sleep(botProperties.getReconnectTimeout());
                } catch (InterruptedException e1) {
                    Thread.currentThread().interrupt();
                    log.error("Error while sleep", e1);
                    return null;
                }
            }
        }
    }

    public void sendMessageToAdmin(String text) {
        var message = SERVICE.getSendMessage(botProperties.getAdminId(), text);
        var event = new SendMessageEvent(this, message, SendMessageEvent.MsgType.SEND_MESSAGE);
        publisher.publishEvent(event);
    }

    private long getTimeInSec() {
        return botProperties.getReconnectTimeout() / 1000;
    }

    public void sendMessageToUser(String chatId, String text) {
        log.info("Send message to chatId: {} with text: {}", chatId, text);
        var message = SERVICE.getSendMessage(chatId, text);
        var event = new SendMessageEvent(this, message, SendMessageEvent.MsgType.SEND_MESSAGE);
        publisher.publishEvent(event);
    }

}
