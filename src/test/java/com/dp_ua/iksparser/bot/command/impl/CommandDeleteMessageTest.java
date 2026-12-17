package com.dp_ua.iksparser.bot.command.impl;

import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.EDIT_MESSAGE_ID;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;

import com.dp_ua.iksparser.bot.abilities.StateService;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;

@ExtendWith(MockitoExtension.class)
class CommandDeleteMessageTest {

    @Mock
    private ApplicationEventPublisher publisher;
    @Mock
    private StateService stateService;
    @InjectMocks
    private CommandDeleteMessage command;

    @Test
    void deletesTheMessageOfTheButtonAndResetsTheChatState() {
        command.execute(message("/deletemessage"));

        var captor = ArgumentCaptor.forClass(SendMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        var deleteMessage = (DeleteMessage) captor.getValue().getMessage();
        assertThat(deleteMessage.getChatId()).isEqualTo(CHAT);
        assertThat(deleteMessage.getMessageId()).isEqualTo(EDIT_MESSAGE_ID);
        assertThat(captor.getValue().getMsgType()).isEqualTo(SendMessageEvent.MsgType.DELETE_MESSAGE);
        verify(stateService).resetState(CHAT);
    }
}
