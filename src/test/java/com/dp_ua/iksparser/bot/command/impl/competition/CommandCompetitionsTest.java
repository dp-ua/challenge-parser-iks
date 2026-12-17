package com.dp_ua.iksparser.bot.command.impl.competition;

import static com.dp_ua.iksparser.bot.command.BaseCommand.DEFAULT_NO_PAGE_ARGUMENT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.EDIT_MESSAGE_ID;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.assertj.core.api.Assertions.assertThat;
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
class CommandCompetitionsTest {
    @Mock
    private CompetitionFacade competitionFacade;
    @Spy
    private JsonReader jsonReader = new JsonReader();
    @InjectMocks
    private CommandCompetitions command;

    @Test
    void shouldReturnCorrectCallbackCommand() {
        var expected = "/competitions {\"pg\":\"1\"}";
        var actual = CommandCompetitions.getCallbackCommand(1);
        assertEquals(expected, actual);
    }

    @Test
    void callbackWithoutPageUsesTheDefaultMarker() {
        assertThat(CommandCompetitions.getCallbackCommand()).isEqualTo("/competitions {\"pg\":\"-1\"}");
    }

    @Test
    void showsThePageFromTheCallback() {
        command.perform(message(CommandCompetitions.getCallbackCommand(2)));

        verify(competitionFacade).showCompetitions(CHAT, 2, EDIT_MESSAGE_ID);
    }

    @Test
    void textCommandWithoutPageUsesTheDefaultMarker() {
        command.perform(message("/competitions"));

        verify(competitionFacade).showCompetitions(CHAT, DEFAULT_NO_PAGE_ARGUMENT, EDIT_MESSAGE_ID);
    }

    @Test
    void commandIsInTheMenu() {
        assertThat(command.isNeedToAddToMenu()).isTrue();
        assertThat(command.description()).isNotBlank();
    }
}
