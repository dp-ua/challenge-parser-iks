package com.dp_ua.iksparser.bot.command;

import lombok.Getter;

@Getter
public enum CommandArgumentName {
    PARTICIPANT_ID("pi"),
    COMPETITION_ID("ci"),
    PAGE("pg"),
    ACTION("a"),
    // "a" is the subscription action (ActionType) run by BaseCommand; the competitions menu has its own key
    LIST_ACTION("la"),
    SEARCH("sh"),
    ;
    private final String value;

    CommandArgumentName(String value) {
        this.value = value;
    }
}