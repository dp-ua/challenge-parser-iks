package com.dp_ua.iksparser.testdata;

import com.dp_ua.iksparser.dba.entity.CompetitionEntity;

/**
 * Factories of {@link CompetitionEntity} for tests. A test that needs a particular field uses a named variant
 * instead of setting fields by hand.
 */
public final class CompetitionTestUtils {

    public static final String COMPETITION_NAME = "Test competition";
    public static final String COMPETITION_URL = "https://example.com/competition";
    public static final String COMPETITION_BEGIN_DATE = "01.01.2023";
    public static final String COMPETITION_END_DATE = "05.01.2023";

    private CompetitionTestUtils() {
    }

    /** A competition with a name and a valid url; no id, status or dates. */
    public static CompetitionEntity competition() {
        var competition = new CompetitionEntity();
        competition.setName(COMPETITION_NAME);
        competition.setUrl(COMPETITION_URL);
        return competition;
    }

    /** A competition with an id and an url unique per id. */
    public static CompetitionEntity competition(long id) {
        var competition = competition();
        competition.setId(id);
        competition.setUrl(COMPETITION_URL + "/" + id);
        return competition;
    }

    public static CompetitionEntity competition(String name, String beginDate) {
        var competition = competition();
        competition.setName(name);
        competition.setBeginDate(beginDate);
        return competition;
    }

    public static CompetitionEntity competition(long id, String name, String beginDate, String endDate, String url) {
        var competition = competition(id);
        competition.setName(name);
        competition.setBeginDate(beginDate);
        competition.setEndDate(endDate);
        competition.setUrl(url);
        return competition;
    }

    /** A competition without an id, as the parser delivers it before it is saved. */
    public static CompetitionEntity competition(String name, String beginDate, String endDate, String url) {
        var competition = competition(name, beginDate);
        competition.setEndDate(endDate);
        competition.setUrl(url);
        return competition;
    }

    public static CompetitionEntity competition(long id, String beginDate, String endDate, String status) {
        var competition = competition(id);
        competition.setBeginDate(beginDate);
        competition.setEndDate(endDate);
        competition.setStatus(status);
        return competition;
    }

    public static CompetitionEntity competitionWithUrl(String url) {
        var competition = competition();
        competition.setUrl(url);
        return competition;
    }

    public static CompetitionEntity competitionWithBeginDate(String beginDate) {
        var competition = competition();
        competition.setBeginDate(beginDate);
        return competition;
    }

    public static CompetitionEntity competitionWithEndDate(String endDate) {
        var competition = competition();
        competition.setEndDate(endDate);
        return competition;
    }
}
