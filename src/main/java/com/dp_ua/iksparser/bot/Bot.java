package com.dp_ua.iksparser.bot;

import java.util.Objects;

import org.springframework.context.ApplicationEventPublisher;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.objects.Update;

import com.dp_ua.iksparser.bot.event.GetMessageEvent;
import com.dp_ua.iksparser.bot.message.ReceivedMessage;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Slf4j
@RequiredArgsConstructor
public class Bot implements LongPollingSingleThreadUpdateConsumer {
    @Getter
    private final String botUsername;
    private final ApplicationEventPublisher publisher;

    /** Updates come one at a time from the library thread; the work is done by listeners of the published event. */
    @Override
    public void consume(Update update) {
        var message = new ReceivedMessage(update);
        log.info("IN chat={} user={} text={}", message.getChatId(), message.getUserName(),
                abbreviate(message.getMessageText()));
        log.debug("Update: {}", update.toString().replace("\n", " "));
        var messageEvent = new GetMessageEvent(this, message);
        publisher.publishEvent(messageEvent);
    }

    private static String abbreviate(String text) {
        if (Objects.isNull(text)) {
            return null;
        }
        var s = text.replace("\n", " ");
        return s.length() > 80 ? s.substring(0, 80) + "..." : s;
    }

}
