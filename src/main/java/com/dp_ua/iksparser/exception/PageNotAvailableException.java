package com.dp_ua.iksparser.exception;

import lombok.Getter;

/**
 * The source site answered with an HTTP error status (404, 5xx ...).
 * Expected situation (e.g. the live page is not created yet), so it is logged without a stack trace.
 */
public class PageNotAvailableException extends RuntimeException {
    @Getter
    private final int statusCode;
    @Getter
    private final String url;

    public PageNotAvailableException(int statusCode, String url, Throwable cause) {
        super("HTTP " + statusCode + " for " + url, cause);
        this.statusCode = statusCode;
        this.url = url;
    }
}
