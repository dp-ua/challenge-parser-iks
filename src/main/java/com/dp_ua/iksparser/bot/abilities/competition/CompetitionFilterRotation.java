package com.dp_ua.iksparser.bot.abilities.competition;

import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.dp_ua.iksparser.dba.dto.CompetitionFilter.FilledMode;
import com.dp_ua.iksparser.service.YearRange;

/**
 * Rotation of the filter values in a circle: "any" -> first value -> ... -> last value -> "any".
 */
public final class CompetitionFilterRotation {

    private static final int MONTH_VALUES = 13;

    private CompetitionFilterRotation() {
    }

    /**
     * @param current the current city; {@code null} (any) or a city that is no longer in the list starts from "any"
     * @param step    1 forward, -1 backward
     * @return the next city, {@code null} means "any"
     */
    public static String city(List<String> cities, String current, int step) {
        var values = new ArrayList<String>();
        values.add(null);
        values.addAll(cities);
        var index = Math.max(values.indexOf(current), 0);
        return values.get(Math.floorMod(index + step, values.size()));
    }

    /**
     * @param current      0 (any) or the number of the month 1-12
     * @param currentMonth the month of today: from "any" a step in either direction starts from it
     * @return 0 (any) or the number of the month 1-12
     */
    public static int month(int current, int step, int currentMonth) {
        if (current == 0) {
            return currentMonth;
        }
        return Math.floorMod(current + step, MONTH_VALUES);
    }

    /**
     * @param range       years of the competitions in the database; without competitions only "any" exists
     * @param current     0 (any) or a year
     * @param currentYear the year of today: from "any" (or from a year outside the range) a step in either direction
     *                    starts from it, moved into the range when the database has no competitions of this year
     * @return 0 (any) or a year from the first to the last year of the range
     */
    public static int year(YearRange range, int current, int step, int currentYear) {
        if (StringUtils.isEmpty(range.getMinYear()) || StringUtils.isEmpty(range.getMaxYear())) {
            return 0;
        }
        var first = Integer.parseInt(range.getMinYear());
        var last = Integer.parseInt(range.getMaxYear());
        if (current < first || current > last) {
            return Math.min(Math.max(currentYear, first), last);
        }
        var values = new ArrayList<Integer>();
        values.add(0);
        for (var year = first; year <= last; year++) {
            values.add(year);
        }
        return values.get(Math.floorMod(values.indexOf(current) + step, values.size()));
    }

    public static FilledMode filled(FilledMode current) {
        var values = FilledMode.values();
        return values[(current.ordinal() + 1) % values.length];
    }
}
