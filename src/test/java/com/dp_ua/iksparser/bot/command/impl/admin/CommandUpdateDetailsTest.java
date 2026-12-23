package com.dp_ua.iksparser.bot.command.impl.admin;

import static com.dp_ua.iksparser.bot.command.CommandTestMessages.CHAT;
import static com.dp_ua.iksparser.bot.command.CommandTestMessages.message;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.dp_ua.iksparser.bot.abilities.action.ActionController;
import com.dp_ua.iksparser.bot.controller.BotController;
import com.dp_ua.iksparser.configuration.TelegramBotProperties;
import com.dp_ua.iksparser.service.cron.CronCompetitionUpdater;
import com.dp_ua.iksparser.service.cron.CronCompetitionUpdater.ManualUpdateResult;

/** The admin starts loading of competition details by hand, outside the cron windows. */
@ExtendWith(MockitoExtension.class)
class CommandUpdateDetailsTest {

    private static final long COMPETITION_ID = 4118866L;

    @Mock
    private CronCompetitionUpdater updater;
    @Mock
    private BotController bot;
    @Mock
    private TelegramBotProperties botProperties;
    @Mock
    private ApplicationEventPublisher publisher;
    @Mock
    private ActionController actionController;
    @InjectMocks
    private CommandUpdateDetails command;

    @BeforeEach
    void admin() {
        when(botProperties.isAdmin(CHAT)).thenReturn(true);
    }

    @Test
    @DisplayName("closest: runs the closest competitions selection and tells how many went to the queue")
    void closest_reportsTheQueuedCount() {
        when(updater.requestClosestUpdates()).thenReturn(3);

        command.execute(message("/updatedetails closest"));

        verify(bot).sendMessageToUser(CHAT, "Queued for update (closest): 3");
    }

    @Test
    @DisplayName("all: runs the daily selection (frozen competitions stay out) and tells the count")
    void all_reportsTheQueuedCount() {
        when(updater.requestAllUpdates()).thenReturn(120);

        command.execute(message("/updatedetails all"));

        verify(bot).sendMessageToUser(CHAT, "Queued for update (all): 120");
    }

    @Test
    void competitionId_isQueuedAlone() {
        when(updater.requestUpdate(COMPETITION_ID)).thenReturn(ManualUpdateResult.QUEUED);

        command.execute(message("/updatedetails " + COMPETITION_ID));

        verify(bot).sendMessageToUser(CHAT, "Competition " + COMPETITION_ID + ": queued for update");
        verify(updater, never()).requestAllUpdates();
        verify(updater, never()).requestClosestUpdates();
    }

    @Test
    void competitionId_alreadyInTheQueue() {
        when(updater.requestUpdate(COMPETITION_ID)).thenReturn(ManualUpdateResult.ALREADY_QUEUED);

        command.execute(message("/updatedetails " + COMPETITION_ID));

        verify(bot).sendMessageToUser(CHAT, "Competition " + COMPETITION_ID + ": already waiting in the queue or being updated");
    }

    @Test
    void competitionId_unknown() {
        when(updater.requestUpdate(COMPETITION_ID)).thenReturn(ManualUpdateResult.NOT_FOUND);

        command.execute(message("/updatedetails " + COMPETITION_ID));

        verify(bot).sendMessageToUser(CHAT, "Competition " + COMPETITION_ID + ": not found");
    }

    @Test
    void competitionId_withoutUsablePage() {
        when(updater.requestUpdate(COMPETITION_ID)).thenReturn(ManualUpdateResult.NO_USABLE_URL);

        command.execute(message("/updatedetails " + COMPETITION_ID));

        verify(bot).sendMessageToUser(CHAT, "Competition " + COMPETITION_ID + ": has no usable page address, nothing to load");
    }

    @Test
    @DisplayName("no argument or an unknown one: the usage is shown and nothing is queued")
    void unknownArgument_showsUsage() {
        command.execute(message("/updatedetails"));
        command.execute(message("/updatedetails everything"));

        verify(bot, org.mockito.Mockito.times(2)).sendMessageToUser(CHAT, CommandUpdateDetails.USAGE);
        verifyNoInteractions(updater);
    }
}
