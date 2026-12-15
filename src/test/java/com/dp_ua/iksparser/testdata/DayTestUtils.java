package com.dp_ua.iksparser.testdata;

import com.dp_ua.iksparser.dba.entity.DayEntity;

/** Factories of {@link DayEntity} for tests. */
public final class DayTestUtils {

    private DayTestUtils() {
    }

    /** Day number {@code number} of January 2023: {@code day(2)} is "02.01.2023", "day2", "Day 2". */
    public static DayEntity day(int number) {
        return new DayEntity("0" + number + ".01.2023", "day" + number, "Day " + number, "Day " + number + " EN");
    }
}
