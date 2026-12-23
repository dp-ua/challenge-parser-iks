package com.dp_ua.iksparser.dba.dto;

import java.util.Objects;

/**
 * Filter of the competitions menu. {@code city == null} and {@code month == 0} mean "any".
 */
public record CompetitionFilter(String city, int month, FilledMode filled) {

    public static final CompetitionFilter NONE = new CompetitionFilter(null, 0, FilledMode.ALL);

    public CompetitionFilter {
        if (Objects.isNull(filled)) {
            filled = FilledMode.ALL;
        }
    }

    public CompetitionFilter withCity(String newCity) {
        return new CompetitionFilter(newCity, month, filled);
    }

    public CompetitionFilter withMonth(int newMonth) {
        return new CompetitionFilter(city, newMonth, filled);
    }

    public CompetitionFilter withFilled(FilledMode newFilled) {
        return new CompetitionFilter(city, month, newFilled);
    }

    public boolean isEmpty() {
        return Objects.isNull(city) && month == 0 && filled == FilledMode.ALL;
    }

    public enum FilledMode {
        ALL, FILLED, NOT_FILLED
    }
}
