package com.dp_ua.iksparser.bot.command.impl.participants;

import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.EDIT_MESSAGE_ID;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.bot.abilities.action.ActionController;
import com.dp_ua.iksparser.bot.abilities.action.ActionType;
import com.dp_ua.iksparser.bot.abilities.participant.ParticipantFacade;

class CommandParticipantDetailsTest {
    CommandParticipantDetails command;
    ParticipantFacade participantsFacade;
    ActionController actionController;

    @BeforeEach
    void setUp() {
        participantsFacade = mock(ParticipantFacade.class);
        actionController = mock(ActionController.class);
        command = new CommandParticipantDetails(participantsFacade, actionController);
    }

    @Test
    void shouldGetCallBackTextWithoutAction() {
        // given
        int page = 1;
        long id = 2;
        var expected = "/shpartdet {\"pg\":\"1\",\"pi\":\"2\"}";
        // when
        var actual = CommandParticipantDetails.getCallbackCommand(page, id);
        // then
        assertEquals(expected, actual);
    }

    @Test
    void shouldGetCallBackTextWithAction() {
        // given
        int page = 1;
        long id = 2;
        var expected = "/shpartdet {\"pg\":\"1\",\"pi\":\"2\",\"a\":\"SUB\"}";
        // when
        var actual = CommandParticipantDetails.getCallbackCommand(page, id, ActionType.SUB);
        // then
        assertEquals(expected, actual);
    }

    @Test
    void performsTheSubscriptionActionBeforeShowingTheDetails() {
        var arguments = "{\"pg\":\"1\",\"pi\":\"2\",\"a\":\"SUB\"}";

        command.perform(message(CommandParticipantDetails.getCallbackCommand(1, 2, ActionType.SUB)));

        var order = inOrder(actionController, participantsFacade);
        order.verify(actionController).performIfPresent(CHAT, arguments);
        order.verify(participantsFacade).showParticipantDetails(CHAT, arguments, EDIT_MESSAGE_ID);
    }
}
