package com.dp_ua.iksparser.testdata;

import com.dp_ua.iksparser.dba.entity.EventEntity;

/** Factories of {@link EventEntity} for tests. */
public final class EventTestUtils {

    public static final String EVENT_NAME = "100m";
    public static final String EVENT_CATEGORY = "Men";
    public static final String EVENT_ROUND = "Final";
    public static final String START_LIST_URL = "https://example.com/start-list";
    public static final String RESULT_URL = "https://example.com/result";

    private static final String NO_URL = "";

    private EventTestUtils() {
    }

    /** An event that is not filled yet: neither start list nor result. */
    public static EventEntity event() {
        return event(EVENT_NAME, NO_URL, NO_URL);
    }

    public static EventEntity eventWithStartList() {
        return event(EVENT_NAME, START_LIST_URL, NO_URL);
    }

    public static EventEntity eventWithStartListAndResult() {
        return event(EVENT_NAME, START_LIST_URL, RESULT_URL);
    }

    public static EventEntity event(String eventName, String startListUrl, String resultUrl) {
        return new EventEntity("10:00", eventName, EVENT_CATEGORY, EVENT_ROUND, startListUrl, resultUrl);
    }
}
