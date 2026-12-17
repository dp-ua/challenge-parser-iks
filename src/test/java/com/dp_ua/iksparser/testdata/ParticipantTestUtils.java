package com.dp_ua.iksparser.testdata;

import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

/** Factories of {@link ParticipantEntity} for tests. */
public final class ParticipantTestUtils {

    public static final String PARTICIPANT_NAME = "Kolya";
    public static final String PARTICIPANT_SURNAME = "Targetov";

    private ParticipantTestUtils() {
    }

    public static ParticipantEntity participant() {
        return participant(PARTICIPANT_NAME, PARTICIPANT_SURNAME);
    }

    public static ParticipantEntity participant(long id) {
        var participant = participant();
        participant.setId(id);
        return participant;
    }

    public static ParticipantEntity participant(String name, String surname) {
        var participant = new ParticipantEntity();
        participant.setName(name);
        participant.setSurname(surname);
        return participant;
    }

    public static ParticipantEntity participant(String name, String surname, String born) {
        var participant = participant(name, surname);
        participant.setBorn(born);
        return participant;
    }

    public static ParticipantEntity participant(String name, String surname, String born, String region, String team,
                                                String url) {
        var participant = participant(name, surname, born);
        participant.setRegion(region);
        participant.setTeam(team);
        participant.setUrl(url);
        return participant;
    }
}
