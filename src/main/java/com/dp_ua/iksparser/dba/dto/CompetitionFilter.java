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

    public enum FilledMode {
        ALL, FILLED, NOT_FILLED
    }
}
