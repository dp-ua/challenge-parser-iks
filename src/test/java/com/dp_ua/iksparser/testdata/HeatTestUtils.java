package com.dp_ua.iksparser.testdata;

import com.dp_ua.iksparser.dba.entity.HeatEntity;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

/** Factories of {@link HeatEntity} and {@link HeatLineEntity} for tests. */
public final class HeatTestUtils {

    public static final String HEAT_NAME = "Heat 1";

    private HeatTestUtils() {
    }

    public static HeatEntity heat() {
        var heat = new HeatEntity();
        heat.setName(HEAT_NAME);
        return heat;
    }

    /** A heat with one line per participant; lanes are numbered from 1. */
    public static HeatEntity heatOf(ParticipantEntity... participants) {
        var heat = heat();
        for (var i = 0; i < participants.length; i++) {
            var line = heatLine(participants[i], i + 1);
            line.setHeat(heat);
            heat.addHeatLine(line);
        }
        return heat;
    }

    public static HeatLineEntity heatLine(ParticipantEntity participant, int lane) {
        var line = new HeatLineEntity();
        line.setParticipant(participant);
        line.setLane(String.valueOf(lane));
        return line;
    }
}
