package com.dp_ua.iksparser.testdata;

import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.DayEntity;

/** Factories of {@link DayEntity} for tests. */
public final class DayTestUtils {

    private DayTestUtils() {
    }

    /** Day number {@code number} of January 2023: {@code day(2)} is "02.01.2023", "day2", "Day 2". */
    public static DayEntity day(int number) {
        return new DayEntity("0" + number + ".01.2023", "day" + number, "Day " + number, "Day " + number + " EN");
    }

    /** The same day (same date and id) as {@link #day(int)} under another label, as after the organizer renamed it. */
    public static DayEntity day(int number, String dayName) {
        var day = day(number);
        day.setDayName(dayName);
        return day;
    }

    /** Day {@code number} that is already part of the competition, on both sides of the relation. */
    public static DayEntity day(int number, CompetitionEntity competition) {
        var day = day(number);
        day.setCompetition(competition);
        competition.addDay(day);
        return day;
    }
}
