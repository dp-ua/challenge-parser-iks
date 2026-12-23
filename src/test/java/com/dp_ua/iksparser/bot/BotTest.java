package com.dp_ua.iksparser.bot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.telegram.telegrambots.meta.api.objects.chat.Chat;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;

import com.dp_ua.iksparser.bot.event.GetMessageEvent;

class BotTest {

    private static final String BOT_NAME = "iks_bot";

    private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
    private final Bot bot = new Bot(BOT_NAME, publisher);

    private static Update updateWithText(String text) {
        var chat = Chat.builder().id(100L).type("private").build();
        var user = User.builder().id(5L).firstName("Ivan").isBot(false).build();
        var message = Message.builder().messageId(1).date(0).chat(chat).from(user).text(text).build();
        var update = new Update();
        update.setMessage(message);
        return update;
    }

    @Test
    void botNameIsTheGivenOne() {
        assertThat(bot.getBotUsername()).isEqualTo(BOT_NAME);
    }

    @Test
    void incomingUpdateIsPublishedAsMessageEvent() {

        bot.consume(updateWithText("/menu"));

        var captor = ArgumentCaptor.forClass(GetMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        var message = captor.getValue().getMessage();
        assertThat(message.getChatId()).isEqualTo("100");
        assertThat(message.getMessageText()).isEqualTo("/menu");
    }

    @Test
    void veryLongTextDoesNotBreakTheLogLine() {
        var text = "x".repeat(200);

        bot.consume(updateWithText(text));

        var captor = ArgumentCaptor.forClass(GetMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        assertThat(captor.getValue().getMessage().getMessageText()).isEqualTo(text);
    }
}
