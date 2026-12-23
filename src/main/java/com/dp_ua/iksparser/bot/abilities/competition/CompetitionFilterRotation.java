package com.dp_ua.iksparser.bot.abilities.competition;

import java.util.ArrayList;
import java.util.List;

import com.dp_ua.iksparser.dba.dto.CompetitionFilter.FilledMode;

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

    public static FilledMode filled(FilledMode current) {
        var values = FilledMode.values();
        return values[(current.ordinal() + 1) % values.length];
    }
}
