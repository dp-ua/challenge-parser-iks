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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dp_ua.iksparser.bot.abilities.action.ActionController;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionListAction;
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

        verify(competitionFacade).showCompetitions(CHAT, CompetitionListAction.PAGE, 2, EDIT_MESSAGE_ID);
    }

    @Test
    void textCommandWithoutPageUsesTheDefaultMarker() {
        command.perform(message("/competitions"));

        verify(competitionFacade).showCompetitions(CHAT, CompetitionListAction.RESET, DEFAULT_NO_PAGE_ARGUMENT, EDIT_MESSAGE_ID);
    }

    @Test
    void callbackWithoutPageUsesTheMarkerAndResets() {
        command.perform(message(CommandCompetitions.getCallbackCommand()));

        verify(competitionFacade).showCompetitions(CHAT, CompetitionListAction.RESET, DEFAULT_NO_PAGE_ARGUMENT, EDIT_MESSAGE_ID);
    }

    @ParameterizedTest
    @EnumSource(CompetitionListAction.class)
    void everyActionSurvivesTheCallbackRoundTrip(CompetitionListAction action) {
        command.perform(message(CommandCompetitions.getCallbackCommand(action)));

        verify(competitionFacade).showCompetitions(CHAT, action, DEFAULT_NO_PAGE_ARGUMENT, EDIT_MESSAGE_ID);
    }

    @Test
    void unknownActionStartsFromScratch() {
        command.perform(message("/competitions {\"la\":\"zzz\"}"));

        verify(competitionFacade).showCompetitions(CHAT, CompetitionListAction.RESET, DEFAULT_NO_PAGE_ARGUMENT, EDIT_MESSAGE_ID);
    }

    @Test
    void menuCallbacksDoNotUseTheSubscriptionActionKey() {
        var actionController = new ActionController(jsonReader, null, null, null);

        for (var action : CompetitionListAction.values()) {
            assertThat(actionController.getActionType(CommandCompetitions.getCallbackCommand(action))).isEmpty();
            assertThat(CommandCompetitions.getCallbackCommand(action)).doesNotContain("\"a\":");
        }
    }

    @Test
    void callbackStaysWithinTheTelegramLimit() {
        for (var action : CompetitionListAction.values()) {
            assertThat(CommandCompetitions.getCallbackCommand(action).getBytes(java.nio.charset.StandardCharsets.UTF_8))
                    .hasSizeLessThanOrEqualTo(64);
        }
    }

    @Test
    void callbackAnswerNamesTheList() {
        assertThat(command.getTextForCallBackAnswer(message("/competitions"))).contains("змагання");
    }

    @Test
    void commandIsInTheMenu() {
        assertThat(command.isNeedToAddToMenu()).isTrue();
        assertThat(command.description()).isNotBlank();
    }
}
