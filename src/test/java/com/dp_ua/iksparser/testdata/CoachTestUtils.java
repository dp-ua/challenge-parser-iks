package com.dp_ua.iksparser.testdata;

import com.dp_ua.iksparser.dba.entity.CoachEntity;

/** Factories of {@link CoachEntity} for tests. */
public final class CoachTestUtils {

    public static final String COACH_NAME = "Coach Petrenko";

    private CoachTestUtils() {
    }

    public static CoachEntity coach() {
        return coach(COACH_NAME);
    }

    public static CoachEntity coach(long id, String name) {
        var coach = coach(name);
        coach.setId(id);
        return coach;
    }

    public static CoachEntity coach(String name) {
        var coach = new CoachEntity();
        coach.setName(name);
        return coach;
    }
}
