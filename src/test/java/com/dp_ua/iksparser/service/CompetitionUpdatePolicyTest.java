package com.dp_ua.iksparser.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competitionWithBeginDate;
import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competitionWithEndDate;
import com.dp_ua.iksparser.configuration.CompetitionProperties;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;

class CompetitionUpdatePolicyTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 18);

    private CompetitionUpdatePolicy policy;

    @BeforeEach
    void setUp() {
        CompetitionProperties properties = new CompetitionProperties();
        properties.setStaleAfterMonths(3);
        policy = new CompetitionUpdatePolicy(properties);
    }

    private CompetitionEntity withEndDate(String endDate) {
        var competition = competitionWithEndDate(endDate);
        competition.setFailedUpdateDays(20);
        return competition;
    }

    @Test
    void endedMoreThanThreeMonthsAgo_isStale() {
        assertTrue(policy.isStale(withEndDate("17.08.2026"), TODAY));
    }

    @Test
    void oldButFewerThanTwentyFailedDays_isNotStale() {
        var competition = withEndDate("17.08.2026");
        competition.setFailedUpdateDays(19);
        assertFalse(policy.isStale(competition, TODAY));
    }

    @Test
    void oldAndNeverFailed_isNotStale() {
        var competition = withEndDate("17.08.2026");
        competition.setFailedUpdateDays(null);
        assertFalse(policy.isStale(competition, TODAY));
    }

    @Test
    void endedExactlyThreeMonthsAgo_isNotStale() {
        assertFalse(policy.isStale(withEndDate("18.08.2026"), TODAY));
    }

    @Test
    void endedRecently_isNotStale() {
        assertFalse(policy.isStale(withEndDate("10.11.2026"), TODAY));
    }

    @Test
    void endsInFuture_isNotStale() {
        assertFalse(policy.isStale(withEndDate("20.12.2026"), TODAY));
    }

    @Test
    void emptyOrNullEndDate_isNotStale() {
        assertFalse(policy.isStale(withEndDate(""), TODAY));
        assertFalse(policy.isStale(withEndDate(null), TODAY));
    }

    @Test
    void unparsableEndDate_isNotStale() {
        assertFalse(policy.isStale(withEndDate("not a date"), TODAY));
    }

    // ---- frequent update window (jobs every 9 / 20 minutes) ----

    @Test
    void frequentWindow_endedWithinSevenDays_isInWindow() {
        assertTrue(policy.isInFrequentWindow(withEndDate("11.11.2026"), TODAY));
    }

    @Test
    void frequentWindow_endedMoreThanSevenDaysAgo_isNotInWindow() {
        assertFalse(policy.isInFrequentWindow(withEndDate("10.11.2026"), TODAY));
    }

    @Test
    void frequentWindow_endsInFuture_isInWindow() {
        assertTrue(policy.isInFrequentWindow(withEndDate("20.12.2026"), TODAY));
    }

    @Test
    void frequentWindow_unknownEndDate_isNotInWindow() {
        assertFalse(policy.isInFrequentWindow(withEndDate(""), TODAY));
        assertFalse(policy.isInFrequentWindow(withEndDate(null), TODAY));
        assertFalse(policy.isInFrequentWindow(withEndDate("not a date"), TODAY));
    }

    // ---- frozen: old and already loaded, nothing will change there ----

    @Test
    void frozen_oldAndFilled_isFrozen() {
        assertTrue(policy.isFrozen(withEndDate("17.08.2026"), TODAY, true));
    }

    @Test
    void frozen_oldButNotFilled_isNotFrozen() {
        assertFalse(policy.isFrozen(withEndDate("17.08.2026"), TODAY, false));
    }

    @Test
    void frozen_recentAndFilled_isNotFrozen() {
        assertFalse(policy.isFrozen(withEndDate("10.11.2026"), TODAY, true));
    }

    @Test
    void frozen_exactlyThreeMonthsAgo_isNotFrozen() {
        assertFalse(policy.isFrozen(withEndDate("18.08.2026"), TODAY, true));
    }

    @Test
    void frozen_unknownEndDate_isNotFrozen() {
        assertFalse(policy.isFrozen(withEndDate(""), TODAY, true));
        assertFalse(policy.isFrozen(withEndDate("not a date"), TODAY, true));
    }

    private CompetitionEntity withBeginDate(String beginDate) {
        return competitionWithBeginDate(beginDate);
    }

    @Test
    void awaitingSchedule_beginsInFutureOrToday_isTrue() {
        assertTrue(policy.isAwaitingSchedule(withBeginDate("20.11.2026"), TODAY));
        assertTrue(policy.isAwaitingSchedule(withBeginDate("18.11.2026"), TODAY));
    }

    @Test
    void awaitingSchedule_alreadyStarted_isFalse() {
        assertFalse(policy.isAwaitingSchedule(withBeginDate("17.11.2026"), TODAY));
    }

    @Test
    void awaitingSchedule_unknownBeginDate_isFalse() {
        assertFalse(policy.isAwaitingSchedule(withBeginDate(null), TODAY));
        assertFalse(policy.isAwaitingSchedule(withBeginDate("not a date"), TODAY));
    }
}
