package com.dp_ua.iksparser.bot.command.impl.participants;

import static com.dp_ua.iksparser.bot.abilities.action.ActionType.SUB;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.EDIT_MESSAGE_ID;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.dp_ua.iksparser.bot.abilities.action.ActionController;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.service.JsonReader;

@ExtendWith(MockitoExtension.class)
class CommandShowHeatLinesInCompetitionForParticipantTest {
    CommandShowHeatLinesInCompetitionForParticipant command;
    @Mock
    CompetitionFacade competitionFacade;
    @Mock
    ActionController actionController;

    @BeforeEach
    void setUp() {
        command = new CommandShowHeatLinesInCompetitionForParticipant(competitionFacade, actionController);
        ReflectionTestUtils.setField(command, "jSonReader", new JsonReader());
    }

    @Test
    void shouldGenerateCorrectCallbackText_withoutAction() {
        var expected = "/shlcfp {\"pi\":\"1\",\"ci\":\"2\"}";
        var actual = CommandShowHeatLinesInCompetitionForParticipant.getCallbackCommand(1, 2);
        assertEquals(expected, actual);
    }

    @Test
    void shouldGenerateCorrectCallbackText_withAction() {
        var expected = "/shlcfp {\"pi\":\"1\",\"ci\":\"2\",\"a\":\"SUB\"}";
        var actual = CommandShowHeatLinesInCompetitionForParticipant.getCallbackCommand(1, 2, SUB);
        assertEquals(expected, actual);
    }

    @Test
    void showsParticipationOfTheParticipantInTheCompetition() {
        command.perform(message(CommandShowHeatLinesInCompetitionForParticipant.getCallbackCommand(11, 22, SUB)));

        verify(competitionFacade).showAthleteCompetitionParticipationDetails(CHAT, EDIT_MESSAGE_ID, 11, 22);
    }

    @Test
    void performsTheSubscriptionActionOfTheArgumentsBeforeShowingTheDetails() {
        command.perform(message(CommandShowHeatLinesInCompetitionForParticipant.getCallbackCommand(11, 22, SUB)));

        var order = inOrder(actionController, competitionFacade);
        order.verify(actionController).performIfPresent(CHAT, "{\"pi\":\"11\",\"ci\":\"22\",\"a\":\"SUB\"}");
        order.verify(competitionFacade).showAthleteCompetitionParticipationDetails(CHAT, EDIT_MESSAGE_ID, 11, 22);
    }
}
