package com.dp_ua.iksparser.bot.command.impl.admin;

import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.dp_ua.iksparser.bot.abilities.action.ActionController;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.bot.controller.BotController;
import com.dp_ua.iksparser.configuration.TelegramBotProperties;
import com.dp_ua.iksparser.exception.ExceptionType;
import com.dp_ua.iksparser.exception.ParsingException;

class AdminCommandsTest {

    private static final String USER = "555";

    @ExtendWith(MockitoExtension.class)
    @Nested
    class Send {
        @Mock
        private BotController bot;
        @Mock
        private TelegramBotProperties botProperties;
        @Mock
        private ApplicationEventPublisher publisher;
        @Mock
        private ActionController actionController;
        @InjectMocks
        private CommandSend command;

        @Test
        void adminSendsTheTextToTheChatFromTheFirstWord() {
            when(botProperties.isAdmin(CHAT)).thenReturn(true);

            command.execute(message("/send " + USER + " hello there"));

            verify(bot).sendMessageToUser(USER, "hello there");
        }

        @Test
        void messageWithoutTextIsNotSent() {
            when(botProperties.isAdmin(CHAT)).thenReturn(true);

            command.execute(message("/send " + USER));

            verifyNoInteractions(bot);
        }

        @Test
        void notAdminCannotSend() {
            command.execute(message("/send " + USER + " hello"));

            verifyNoInteractions(bot);
        }
    }

    @ExtendWith(MockitoExtension.class)
    @Nested
    class Update {
        @Mock
        private BotController bot;
        @Mock
        private CompetitionFacade competitionFacade;
        @Mock
        private TelegramBotProperties botProperties;
        @Mock
        private ApplicationEventPublisher publisher;
        @Mock
        private ActionController actionController;
        @InjectMocks
        private CommandUpdate command;

        @Test
        void adminUpdatesTheListOfTheGivenYear() throws ParsingException {
            when(botProperties.isAdmin(CHAT)).thenReturn(true);

            command.execute(message("/update 2025"));

            verify(bot).sendMessageToUser(CHAT, "Updating competitions list for year: 2025");
            verify(competitionFacade).updateCompetitionsList(2025);
        }

        @Test
        void yearOutOfRangeIsIgnored() throws ParsingException {
            when(botProperties.isAdmin(CHAT)).thenReturn(true);

            command.execute(message("/update 1999"));

            verify(competitionFacade, never()).updateCompetitionsList(anyInt());
        }

        @Test
        void missingYearIsIgnored() throws ParsingException {
            when(botProperties.isAdmin(CHAT)).thenReturn(true);

            command.execute(message("/update"));

            verify(competitionFacade, never()).updateCompetitionsList(anyInt());
        }

        @Test
        void parsingFailureDoesNotBreakTheCommand() throws ParsingException {
            when(botProperties.isAdmin(CHAT)).thenReturn(true);
            doThrow(new ParsingException("page changed", ExceptionType.CANT_PARSE_DAYS))
                    .when(competitionFacade).updateCompetitionsList(2025);

            command.execute(message("/update 2025"));

            verify(competitionFacade).updateCompetitionsList(2025);
        }

        @Test
        void notAdminCannotUpdate() throws ParsingException {
            command.execute(message("/update 2025"));

            verify(competitionFacade, never()).updateCompetitionsList(anyInt());
        }
    }
}
