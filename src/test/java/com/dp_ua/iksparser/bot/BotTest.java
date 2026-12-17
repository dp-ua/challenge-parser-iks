package com.dp_ua.iksparser.bot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.telegram.telegrambots.meta.api.objects.Chat;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;

import com.dp_ua.iksparser.bot.event.GetMessageEvent;

class BotTest {

    private static final String BOT_NAME = "iks_bot";

    private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
    private final Bot bot = new Bot("token", BOT_NAME);

    private static Update updateWithText(String text) {
        var chat = new Chat();
        chat.setId(100L);
        var user = new User();
        user.setId(5L);
        user.setFirstName("Ivan");
        var message = new Message();
        message.setChat(chat);
        message.setFrom(user);
        message.setText(text);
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
        bot.publisher = publisher;

        bot.onUpdateReceived(updateWithText("/menu"));

        var captor = ArgumentCaptor.forClass(GetMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        var message = captor.getValue().getMessage();
        assertThat(message.getChatId()).isEqualTo("100");
        assertThat(message.getMessageText()).isEqualTo("/menu");
    }

    @Test
    void veryLongTextDoesNotBreakTheLogLine() {
        bot.publisher = publisher;
        var text = "x".repeat(200);

        bot.onUpdateReceived(updateWithText(text));

        var captor = ArgumentCaptor.forClass(GetMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        assertThat(captor.getValue().getMessage().getMessageText()).isEqualTo(text);
    }
}
