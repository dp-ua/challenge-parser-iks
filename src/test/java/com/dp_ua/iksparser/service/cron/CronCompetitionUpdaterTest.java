package com.dp_ua.iksparser.service.cron;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.testdata.CompetitionTestUtils;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.configuration.CompetitionProperties;
import com.dp_ua.iksparser.configuration.Constants;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.service.CompetitionService;
import com.dp_ua.iksparser.exception.ExceptionType;
import com.dp_ua.iksparser.exception.ParsingException;
import com.dp_ua.iksparser.service.CompetitionUpdatePolicy;
import com.dp_ua.iksparser.service.CompetitionUpdateQueue;
import com.dp_ua.iksparser.service.UpdateBackoff;

class CronCompetitionUpdaterTest {

    private CompetitionService competitionService;
    private CompetitionUpdateQueue updateQueue;
    private CompetitionFacade competitionFacade;
    private UpdateBackoff backoff;
    private CronCompetitionUpdater updater;

    @BeforeEach
    void setUp() {
        competitionService = mock(CompetitionService.class);
        when(competitionService.getParsedDate(anyString())).thenCallRealMethod();
        updateQueue = mock(CompetitionUpdateQueue.class);
        var policy = new CompetitionUpdatePolicy(new CompetitionProperties());
        competitionFacade = mock(CompetitionFacade.class);
        backoff = new UpdateBackoff();
        updater = new CronCompetitionUpdater(competitionService, competitionFacade, updateQueue, policy, backoff);
    }

    private static String date(LocalDate date) {
        return date.format(Constants.FORMATTER);
    }

    private CompetitionEntity competition(long id, LocalDate begin, LocalDate end, String status) {
        return CompetitionTestUtils.competition(id, date(begin), date(end), status);
    }

    private CompetitionEntity finishedCompetition(long id, LocalDate end) {
        return competition(id, end.minusDays(1), end, "Завершено");
    }

    // ---- daily job ----

    @Test
    void dailyUpdate_skipsStaleCompetitions() {
        var stale = finishedCompetition(1, LocalDate.now().minusMonths(4));
        stale.setFailedUpdateDays(20);
        var fresh = finishedCompetition(2, LocalDate.now().minusDays(5));
        when(competitionService.findAllOrderByUpdated()).thenReturn(List.of(stale, fresh));
        when(competitionService.findFilledCompetitionIds()).thenReturn(Set.of());

        updater.updateAllCompetitionsDetails();

        verify(updateQueue, times(1)).requestUpdate(anyLong());
        verify(updateQueue).requestUpdate(2L);
    }

    @Test
    void dailyUpdate_skipsFrozenCompetitions_butKeepsOldNotLoadedAndRecent() {
        var oldFilled = finishedCompetition(1, LocalDate.now().minusMonths(6));
        var oldNotLoaded = finishedCompetition(2, LocalDate.now().minusMonths(6));
        var recentFilled = finishedCompetition(3, LocalDate.now().minusDays(30));
        when(competitionService.findAllOrderByUpdated()).thenReturn(List.of(oldFilled, oldNotLoaded, recentFilled));
        when(competitionService.findFilledCompetitionIds()).thenReturn(Set.of(1L, 3L));

        updater.updateAllCompetitionsDetails();

        verify(updateQueue, never()).requestUpdate(1L);
        verify(updateQueue).requestUpdate(2L);
        verify(updateQueue).requestUpdate(3L);
    }

    // ---- every 9 minutes: competitions with events without links ----

    @Test
    void notFilledEvents_onlyCompetitionsFromFrequentWindow() {
        var old = finishedCompetition(1, LocalDate.now().minusYears(1));
        var recent = finishedCompetition(2, LocalDate.now().minusDays(2));
        when(competitionService.findCompetitionsWithNotFilledEvents()).thenReturn(List.of(old, recent));

        updater.checkNotFilledEvents();

        verify(updateQueue, never()).requestUpdate(1L);
        verify(updateQueue).requestUpdate(2L);
    }

    // ---- every 20 minutes: closest, not finished competitions ----

    @Test
    void closestCompetitions_ignoreOldCompetitionsWithStuckStatus() {
        var today = LocalDate.now();
        var stuckOld = competition(1, today.minusYears(1), today.minusYears(1).plusDays(1), "Заплановано");
        var upcoming = competition(2, today.plusDays(3), today.plusDays(4), "Відбудеться");
        var inProgress = competition(3, today.minusDays(1), today.plusDays(1), "Проводиться");
        var finished = finishedCompetition(4, today.minusDays(2));
        when(competitionService.findAllOrderByBeginDateDesc()).thenReturn(List.of(stuckOld, upcoming, inProgress, finished));

        updater.updateClosestCompetitionDetails();

        verify(updateQueue, never()).requestUpdate(1L);
        verify(updateQueue).requestUpdate(2L);
        verify(updateQueue).requestUpdate(3L);
        verify(updateQueue, never()).requestUpdate(4L);
    }

    // ---- url checks ----

    @Test
    void competitionsWithoutValidUrl_areNotQueued() {
        var noUrl = finishedCompetition(1, LocalDate.now().minusDays(1));
        noUrl.setUrl("");
        var pdf = finishedCompetition(2, LocalDate.now().minusDays(1));
        pdf.setUrl("https://example.com/file.pdf");
        when(competitionService.findAllOrderByUpdated()).thenReturn(List.of(noUrl, pdf));
        when(competitionService.findFilledCompetitionIds()).thenReturn(Set.of());

        updater.updateAllCompetitionsDetails();

        verify(updateQueue, never()).requestUpdate(anyLong());
    }

    // ---- competitions list ----

    @Test
    void listUpdate_inOrdinaryMonth_loadsOnlyCurrentYear() throws Throwable {
        updater.updateCompetitionsList(LocalDate.of(2026, 6, 10));

        verify(competitionFacade).updateCompetitionsList(2026);
        verify(competitionFacade, times(1)).updateCompetitionsList(anyInt());
    }

    @Test
    void listUpdate_fromDecember20_alsoLoadsNextYear() throws Throwable {
        updater.updateCompetitionsList(LocalDate.of(2026, 12, 20));

        verify(competitionFacade).updateCompetitionsList(2026);
        verify(competitionFacade).updateCompetitionsList(2027);
    }

    @Test
    void listUpdate_beforeDecember20_doesNotLoadNextYear() throws Throwable {
        updater.updateCompetitionsList(LocalDate.of(2026, 12, 19));

        verify(competitionFacade, never()).updateCompetitionsList(2027);
    }

    @Test
    void listUpdate_parsingFailure_doesNotStopTheNextYear() throws Throwable {
        doThrow(new ParsingException("calendar is broken", ExceptionType.CANT_PARSE_DAYS))
                .when(competitionFacade).updateCompetitionsList(2026);

        updater.updateCompetitionsList(LocalDate.of(2026, 12, 25));

        verify(competitionFacade).updateCompetitionsList(2027);
    }

    // ---- first start ----

    @Test
    void firstStart_withEmptyDatabase_loadsCurrentYear() throws Throwable {
        when(competitionService.count()).thenReturn(0L);

        updater.onApplicationEvent(null);

        verify(competitionFacade).updateCompetitionsList(LocalDate.now().getYear());
    }

    @Test
    void firstStart_withCompetitionsInDatabase_loadsNothing() throws Throwable {
        when(competitionService.count()).thenReturn(3L);

        updater.onApplicationEvent(null);

        verify(competitionFacade, never()).updateCompetitionsList(anyInt());
    }

    // ---- backoff ----

    @Test
    void competitionInBackoff_isNotQueued() {
        var failing = finishedCompetition(1, LocalDate.now().minusDays(1));
        var healthy = finishedCompetition(2, LocalDate.now().minusDays(1));
        backoff.registerFailure(1L);
        backoff.registerFailure(1L);
        backoff.registerFailure(1L);
        when(competitionService.findAllOrderByUpdated()).thenReturn(List.of(failing, healthy));
        when(competitionService.findFilledCompetitionIds()).thenReturn(Set.of());

        updater.updateAllCompetitionsDetails();

        verify(updateQueue, never()).requestUpdate(1L);
        verify(updateQueue).requestUpdate(2L);
    }

    // ---- on demand (admin) ----

    @Test
    void requestAllUpdates_returnsHowManyWentToTheQueue_andSkipsBackoff() {
        var failing = finishedCompetition(1, LocalDate.now().minusDays(1));
        var healthy = finishedCompetition(2, LocalDate.now().minusDays(1));
        backoff.registerFailure(1L);
        backoff.registerFailure(1L);
        backoff.registerFailure(1L);
        when(competitionService.findAllOrderByUpdated()).thenReturn(List.of(failing, healthy));
        when(competitionService.findFilledCompetitionIds()).thenReturn(Set.of());
        when(updateQueue.requestUpdate(2L)).thenReturn(true);

        assertThat(updater.requestAllUpdates()).isEqualTo(1);
    }

    @Test
    void requestAllUpdates_doesNotCountCompetitionsAlreadyInTheQueue() {
        var recent = finishedCompetition(2, LocalDate.now().minusDays(1));
        when(competitionService.findAllOrderByUpdated()).thenReturn(List.of(recent));
        when(competitionService.findFilledCompetitionIds()).thenReturn(Set.of());
        when(updateQueue.requestUpdate(2L)).thenReturn(false);

        assertThat(updater.requestAllUpdates()).isZero();
    }

    @Test
    void requestClosestUpdates_queuesOnlyUnfinishedCompetitionsNearToday() {
        var soon = competition(1, LocalDate.now().plusDays(2), LocalDate.now().plusDays(3), "Заплановано");
        var finished = finishedCompetition(2, LocalDate.now().minusDays(1));
        var far = competition(3, LocalDate.now().plusMonths(2), LocalDate.now().plusMonths(2).plusDays(1), "Заплановано");
        when(competitionService.findAllOrderByBeginDateDesc()).thenReturn(List.of(far, soon, finished));
        when(updateQueue.requestUpdate(1L)).thenReturn(true);

        assertThat(updater.requestClosestUpdates()).isEqualTo(1);

        verify(updateQueue, never()).requestUpdate(2L);
        verify(updateQueue, never()).requestUpdate(3L);
    }

    @Test
    @DisplayName("one competition is queued even when it is frozen, stale or in backoff")
    void requestUpdate_ignoresWindowFreezeStaleAndBackoff() {
        var old = finishedCompetition(7, LocalDate.now().minusYears(1));
        old.setFailedUpdateDays(20);
        backoff.registerFailure(7L);
        backoff.registerFailure(7L);
        backoff.registerFailure(7L);
        when(competitionService.findById(7L)).thenReturn(old);
        when(updateQueue.requestUpdate(7L)).thenReturn(true);

        assertThat(updater.requestUpdate(7L)).isEqualTo(CronCompetitionUpdater.ManualUpdateResult.QUEUED);
    }

    @Test
    void requestUpdate_reportsAnAlreadyQueuedCompetition() {
        when(competitionService.findById(7L)).thenReturn(finishedCompetition(7, LocalDate.now()));
        when(updateQueue.requestUpdate(7L)).thenReturn(false);

        assertThat(updater.requestUpdate(7L)).isEqualTo(CronCompetitionUpdater.ManualUpdateResult.ALREADY_QUEUED);
    }

    @Test
    void requestUpdate_unknownCompetition() {
        assertThat(updater.requestUpdate(404L)).isEqualTo(CronCompetitionUpdater.ManualUpdateResult.NOT_FOUND);

        verify(updateQueue, never()).requestUpdate(anyLong());
    }

    @Test
    void requestUpdate_competitionWithoutUsableUrl() {
        var withoutUrl = finishedCompetition(8, LocalDate.now());
        withoutUrl.setUrl("");
        when(competitionService.findById(8L)).thenReturn(withoutUrl);

        assertThat(updater.requestUpdate(8L)).isEqualTo(CronCompetitionUpdater.ManualUpdateResult.NO_USABLE_URL);

        verify(updateQueue, never()).requestUpdate(anyLong());
    }
}
