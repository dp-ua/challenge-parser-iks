package com.dp_ua.iksparser.bot.abilities.competition;

import java.util.Arrays;
import java.util.Optional;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * What the user did on the competitions list. The code is the value of the {@code a} argument of the callback.
 */
@Getter
@RequiredArgsConstructor
public enum CompetitionListAction {
    /** Entering the menu: filters are cleared, the page closest to today is shown. */
    RESET("reset"),
    /** Another page of the current list; the page number is a separate argument. */
    PAGE("page"),
    /** The page closest to today in the current list. */
    TODAY("today"),
    /** The list as the user left it (back from a competition). */
    KEEP("keep"),
    CITY_NEXT("c+"),
    CITY_PREVIOUS("c-"),
    MONTH_NEXT("m+"),
    MONTH_PREVIOUS("m-"),
    YEAR_NEXT("y+"),
    YEAR_PREVIOUS("y-"),
    FILLED_NEXT("f+");

    private final String code;

    public static Optional<CompetitionListAction> fromCode(String code) {
        return Arrays.stream(values()).filter(action -> action.code.equals(code)).findFirst();
    }
}
