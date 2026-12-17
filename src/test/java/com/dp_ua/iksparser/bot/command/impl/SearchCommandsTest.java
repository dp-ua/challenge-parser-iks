package com.dp_ua.iksparser.bot.command.impl;

import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.EDIT_MESSAGE_ID;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.service.JsonReader;

/** The commands of the search dialog only pass the competition id or the typed text to the facade. */
@ExtendWith(MockitoExtension.class)
class SearchCommandsTest {

    private static final long COMPETITION_ID = 42;

    @Mock
    private CompetitionFacade competitionFacade;
    @Spy
    private JsonReader jsonReader = new JsonReader();
    @InjectMocks
    private CommandSearchByName searchByName;
    @InjectMocks
    private CommandSearchByNameWithName searchByNameWithName;
    @InjectMocks
    private CommandSearchByCoach searchByCoach;
    @InjectMocks
    private CommandSearchByCoachWithName searchByCoachWithName;
    @InjectMocks
    private CommandSearchByBibNumber searchByBibNumber;
    @InjectMocks
    private CommandSearchByBibNumberWithBib searchByBibNumberWithBib;

    @Test
    void searchByNameStartsTheDialogForTheCompetition() {
        searchByName.perform(message("/searchbyname 42"));

        verify(competitionFacade).startSearchByName(CHAT, COMPETITION_ID, EDIT_MESSAGE_ID);
    }

    @Test
    void searchByCoachStartsTheDialogForTheCompetition() {
        searchByCoach.perform(message("/searchbycoach 42"));

        verify(competitionFacade).startSearchByCoach(CHAT, COMPETITION_ID, EDIT_MESSAGE_ID);
    }

    @Test
    void searchByBibNumberStartsTheDialogForTheCompetitionFromJson() {
        searchByBibNumber.perform(message(CommandSearchByBibNumber.getCallbackCommand(COMPETITION_ID)));

        verify(competitionFacade).startSearchByBibNumber(CHAT, COMPETITION_ID, EDIT_MESSAGE_ID);
    }

    @Test
    void typedNameIsPassedAsTheWholeArgument() {
        var text = CommandSearchByNameWithName.getTextForState(COMPETITION_ID).replace("{}", "Ivan");

        searchByNameWithName.perform(message(text));

        verify(competitionFacade).searchingByName(CHAT, argumentOf(text), EDIT_MESSAGE_ID);
    }

    @Test
    void typedCoachNameIsPassedAsTheWholeArgument() {
        var text = CommandSearchByCoachWithName.getTextForState(COMPETITION_ID).replace("{}", "Petrov");

        searchByCoachWithName.perform(message(text));

        verify(competitionFacade).searchingByCoachWithName(CHAT, argumentOf(text), EDIT_MESSAGE_ID);
    }

    @Test
    void typedBibIsPassedAsTheWholeArgument() {
        var text = CommandSearchByBibNumberWithBib.getTextForState(COMPETITION_ID).replace("{}", "123");

        searchByBibNumberWithBib.perform(message(text));

        verify(competitionFacade).searchingByBibNumber(CHAT, argumentOf(text), EDIT_MESSAGE_ID);
    }

    private static String argumentOf(String commandText) {
        return commandText.substring(commandText.indexOf('{'));
    }
}
