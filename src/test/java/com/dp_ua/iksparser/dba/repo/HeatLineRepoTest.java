package com.dp_ua.iksparser.dba.repo;

import com.dp_ua.iksparser.testdata.CoachTestUtils;
import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.DayTestUtils.day;
import static com.dp_ua.iksparser.testdata.EventTestUtils.eventWithStartList;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heat;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatLine;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import com.dp_ua.iksparser.dba.entity.CoachEntity;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.HeatEntity;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

/**
 * The custom JPQL of {@link HeatLineRepo}: heat lines of one competition found by coach, bib, surname or participant.
 * The same participant and coach take part in two competitions, so a wrong competition filter is visible.
 */
@DataJpaTest
class HeatLineRepoTest {

    private static final String BIB_IVAN = "11";
    private static final String BIB_PETRO = "22";

    @Autowired
    private HeatLineRepo repo;
    @Autowired
    private TestEntityManager em;

    private CompetitionEntity first;
    private CompetitionEntity second;
    private ParticipantEntity ivan;
    private ParticipantEntity petro;
    private CoachEntity coachOfIvan;
    private HeatLineEntity ivanInFirst;
    private HeatLineEntity petroInFirst;
    private HeatLineEntity ivanInSecond;

    @BeforeEach
    void setUp() {
        ivan = em.persist(participant("Ivan", "Petrenko"));
        petro = em.persist(participant("Petro", "Ivanenko"));
        coachOfIvan = coach("Coach One");
        var coachOfPetro = coach("Coach Two");

        first = competition("First", "01.01.2024");
        ivanInFirst = addHeatLine(first, ivan, BIB_IVAN, coachOfIvan);
        petroInFirst = addHeatLine(first, petro, BIB_PETRO, coachOfPetro);
        em.persist(first);

        second = competition("Second", "01.01.2025");
        ivanInSecond = addHeatLine(second, ivan, BIB_IVAN, coachOfIvan);
        em.persist(second);
        em.flush();
        em.clear();
    }

    private CoachEntity coach(String name) {
        return em.persist(CoachTestUtils.coach(name));
    }

    /** Builds day-event-heat for the competition and puts one participant into the heat. */
    private HeatLineEntity addHeatLine(CompetitionEntity competition, ParticipantEntity participant, String bib,
                                       CoachEntity coach) {
        var day = day(1);
        day.setCompetition(competition);
        competition.addDay(day);
        var event = eventWithStartList();
        event.setDay(day);
        day.addEvent(event);
        var heat = heat();
        heat.setEvent(event);
        event.addHeat(heat);
        return addLine(heat, participant, bib, coach);
    }

    private HeatLineEntity addLine(HeatEntity heat, ParticipantEntity participant, String bib, CoachEntity coach) {
        var line = heatLine(participant, 1);
        line.setBib(bib);
        line.setHeat(heat);
        line.addCoach(coach);
        heat.addHeatLine(line);
        return line;
    }

    private static java.util.List<Long> ids(java.util.List<HeatLineEntity> lines) {
        return lines.stream().map(HeatLineEntity::getId).toList();
    }

    @Test
    @DisplayName("by coach: only the lines of that competition, only that coach")
    void byCoach() {
        assertThat(ids(repo.getHeatLinesInCompetitionWhereCoachIs(first.getId(), coachOfIvan.getId())))
                .containsExactly(ivanInFirst.getId());
    }

    @Test
    void byBib_isLimitedToCompetition() {
        assertThat(ids(repo.getHeatLinesInCompetitionByBib(second.getId(), BIB_IVAN)))
                .containsExactly(ivanInSecond.getId());
        assertThat(repo.getHeatLinesInCompetitionByBib(second.getId(), BIB_PETRO)).isEmpty();
    }

    @Test
    @DisplayName("by surname: a part of the surname in any case")
    void bySurnamePart() {
        assertThat(ids(repo.getHeatLinesInCompetitionByParticipantSurname(first.getId(), "PETREN")))
                .containsExactly(ivanInFirst.getId());
        assertThat(repo.getHeatLinesInCompetitionByParticipantSurname(first.getId(), "nobody")).isEmpty();
    }

    @Test
    @DisplayName("by surname: an escaped % is a literal character, so it matches no surname")
    void bySurname_escapedPercentIsLiteral() {
        assertThat(repo.getHeatLinesInCompetitionByParticipantSurname(first.getId(), "\\%")).isEmpty();
    }

    @Test
    void byParticipant_isLimitedToCompetition() {
        assertThat(ids(repo.getHeatLinesInCompetitionByParticipantId(first.getId(), ivan.getId())))
                .containsExactly(ivanInFirst.getId());
        assertThat(ids(repo.getHeatLinesInCompetitionByParticipantId(second.getId(), ivan.getId())))
                .containsExactly(ivanInSecond.getId());
        assertThat(repo.getHeatLinesInCompetitionByParticipantId(second.getId(), petro.getId())).isEmpty();
    }

    @Test
    void petroIsOnlyInTheFirstCompetition() {
        assertThat(ids(repo.getHeatLinesInCompetitionByParticipantId(first.getId(), petro.getId())))
                .containsExactly(petroInFirst.getId());
    }
}
