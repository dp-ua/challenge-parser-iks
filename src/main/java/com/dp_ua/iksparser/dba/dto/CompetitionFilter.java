package com.dp_ua.iksparser.dba.dto;

import java.util.Objects;

/**
 * Filter of the competitions menu. {@code city == null}, {@code month == 0} and {@code year == 0} mean "any".
 */
public record CompetitionFilter(String city, int month, int year, FilledMode filled) {

    public static final CompetitionFilter NONE = new CompetitionFilter(null, 0, 0, FilledMode.ALL);

    public CompetitionFilter {
        if (Objects.isNull(filled)) {
            filled = FilledMode.ALL;
        }
    }

    public CompetitionFilter withCity(String newCity) {
        return new CompetitionFilter(newCity, month, year, filled);
    }

    public CompetitionFilter withMonth(int newMonth) {
        return new CompetitionFilter(city, newMonth, year, filled);
    }

    public CompetitionFilter withYear(int newYear) {
        return new CompetitionFilter(city, month, newYear, filled);
    }

    public CompetitionFilter withFilled(FilledMode newFilled) {
        return new CompetitionFilter(city, month, year, newFilled);
    }

    public boolean isEmpty() {
        return Objects.isNull(city) && month == 0 && year == 0 && filled == FilledMode.ALL;
    }

    public enum FilledMode {
        ALL, FILLED, NOT_FILLED
    }
}
