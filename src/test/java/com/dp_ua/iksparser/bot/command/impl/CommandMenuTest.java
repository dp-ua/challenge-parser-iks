package com.dp_ua.iksparser.bot.command.impl;

import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.EDIT_MESSAGE_ID;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dp_ua.iksparser.bot.abilities.MainFacade;

@ExtendWith(MockitoExtension.class)
class CommandMenuTest {

    @Mock
    private MainFacade mainFacade;
    @InjectMocks
    private CommandMenu command;

    @Test
    void menuWithoutArgumentIsShownWithEmptyArgument() {
        command.perform(message("/menu"));

        verify(mainFacade).menu(CHAT, "", EDIT_MESSAGE_ID);
    }

    @Test
    void argumentAfterCommandIsPassedToTheMenu() {
        command.perform(message("/menu 3"));

        verify(mainFacade).menu(CHAT, "3", EDIT_MESSAGE_ID);
    }

    @Test
    void menuIsInTheMenuItself() {
        assertThat(command.isNeedToAddToMenu()).isTrue();
        assertThat(command.description()).isNotBlank();
        assertThat(CommandMenu.getCallBackCommand()).isEqualTo("/menu");
    }
}
