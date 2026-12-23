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

    /** @return 0 (any) or the number of the month 1-12 */
    public static int month(int current, int step) {
        return Math.floorMod(current + step, MONTH_VALUES);
    }

    /**
     * @param range   years of the competitions in the database; without competitions only "any" exists
     * @param current 0 (any) or a year; a year outside the range starts from "any"
     * @return 0 (any) or a year from the first to the last year of the range
     */
    public static int year(YearRange range, int current, int step) {
        var values = new ArrayList<Integer>();
        values.add(0);
        if (StringUtils.isNotEmpty(range.getMinYear()) && StringUtils.isNotEmpty(range.getMaxYear())) {
            for (var year = Integer.parseInt(range.getMinYear()); year <= Integer.parseInt(range.getMaxYear()); year++) {
                values.add(year);
            }
        }
        var index = Math.max(values.indexOf(current), 0);
        return values.get(Math.floorMod(index + step, values.size()));
    }

    public static FilledMode filled(FilledMode current) {
        var values = FilledMode.values();
        return values[(current.ordinal() + 1) % values.length];
    }
}
