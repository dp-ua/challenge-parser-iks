package com.dp_ua.iksparser.bot.command.impl.participants;

import static com.dp_ua.iksparser.bot.command.BaseCommand.DEFAULT_NO_PAGE_ARGUMENT;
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

import com.dp_ua.iksparser.bot.abilities.action.ActionController;
import com.dp_ua.iksparser.bot.abilities.participant.ParticipantFacade;

@ExtendWith(MockitoExtension.class)
class CommandParticipantsTest {

    @Mock
    private ParticipantFacade participantsFacade;
    @Mock
    private ActionController actionController;
    @InjectMocks
    private CommandParticipants command;
    @InjectMocks
    private CommandParticipantDetails details;
    @InjectMocks
    private CommandShowFindAllParticipants findAll;

    @Test
    void pageFromTheArgumentIsShown() {
        command.perform(message("/participants 2"));

        verify(participantsFacade).showParticipants(CHAT, 2, EDIT_MESSAGE_ID);
    }

    @Test
    void withoutArgumentTheDefaultPageMarkerIsPassed() {
        command.perform(message("/participants"));

        verify(participantsFacade).showParticipants(CHAT, DEFAULT_NO_PAGE_ARGUMENT, EDIT_MESSAGE_ID);
    }

    @Test
    void commandIsInTheMenu() {
        assertThat(command.isNeedToAddToMenu()).isTrue();
        assertThat(command.description()).isNotBlank();
        assertThat(CommandParticipants.getCallbackCommand()).isEqualTo("/participants");
    }

    @Test
    void detailsCommandPassesTheJsonArgumentAsIs() {
        details.perform(message(CommandParticipantDetails.getCallbackCommand(1, 2)));

        verify(participantsFacade).showParticipantDetails(CHAT, "{\"pg\":\"1\",\"pi\":\"2\"}", EDIT_MESSAGE_ID);
    }

    @Test
    void findAllCommandPassesTheJsonArgumentAsIs() {
        findAll.perform(message(CommandShowFindAllParticipants.getCallbackCommand(3, "Iva")));

        verify(participantsFacade).showFindAllParticipants(CHAT, "{\"pg\":\"3\",\"sh\":\"Iva\"}", EDIT_MESSAGE_ID);
    }
}
