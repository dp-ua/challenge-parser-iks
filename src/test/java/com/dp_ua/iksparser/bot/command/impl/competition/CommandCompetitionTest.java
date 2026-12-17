package com.dp_ua.iksparser.bot.command.impl.competition;

import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.EDIT_MESSAGE_ID;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.service.JsonReader;

@ExtendWith(MockitoExtension.class)
class CommandCompetitionTest {
    @Mock
    private CompetitionFacade competitionFacade;
    @Spy
    private JsonReader jsonReader = new JsonReader();
    @InjectMocks
    private CommandCompetition command;

    @Test
    void shouldReturnCorrectCallbackCommand() {
        var expected = "/competition {\"ci\":\"1\"}";
        var actual = CommandCompetition.getCallbackCommand(1);
        assertEquals(expected, actual);
    }

    @Test
    void showsTheCompetitionFromTheCallback() {
        command.perform(message(CommandCompetition.getCallbackCommand(4118866)));

        verify(competitionFacade).showCompetition(CHAT, 4118866, EDIT_MESSAGE_ID);
    }
}
