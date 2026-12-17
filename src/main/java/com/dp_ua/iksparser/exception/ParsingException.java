package com.dp_ua.iksparser.exception;

import lombok.Getter;

public class ParsingException extends Exception {
    @Getter
    private final ExceptionType type;

    public ParsingException(String text, ExceptionType type) {
        super(text);
        this.type = type;
    }
}
