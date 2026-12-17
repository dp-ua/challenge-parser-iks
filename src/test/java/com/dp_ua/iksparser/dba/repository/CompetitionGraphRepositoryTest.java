package com.dp_ua.iksparser.dba.repository;

import com.dp_ua.iksparser.dba.entity.CoachEntity;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.repo.CoachRepo;
import com.dp_ua.iksparser.dba.repo.CompetitionRepo;
import com.dp_ua.iksparser.dba.repo.ParticipantRepo;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static com.dp_ua.iksparser.testdata.CoachTestUtils.coach;
import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.DayTestUtils.day;
import static com.dp_ua.iksparser.testdata.EventTestUtils.eventWithStartListAndResult;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heat;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatLine;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The whole chain competition - day - event - heat - heat line - participant / coach is saved through the competition
 * (cascade) and read back with all links in both directions.
 */
@DataJpaTest
class CompetitionGraphRepositoryTest {

    private static final String[] METADATA = {"id", "created", "updated"};

    @Autowired
    private CompetitionRepo competitionRepo;
    @Autowired
    private ParticipantRepo participantRepo;
    @Autowired
    private CoachRepo coachRepo;
    @Autowired
    private EntityManager entityManager;

    private CompetitionEntity competition;
    private ParticipantEntity participant;
    private CoachEntity coach;
    private HeatLineEntity heatLine;

    @BeforeEach
    void saveGraph() {
        participant = participantRepo.save(participant());
        coach = coachRepo.save(coach());

        competition = competition();
        var day = day(1);
        var event = eventWithStartListAndResult();
        var heat = heat();
        heatLine = heatLine(participant, 1);
        heatLine.setBib("bib");

        competition.addDay(day);
        day.setCompetition(competition);
        day.addEvent(event);
        event.setDay(day);
        event.addHeat(heat);
        heat.setEvent(event);
        heat.addHeatLine(heatLine);
        heatLine.setHeat(heat);
        participant.addHeatLine(heatLine);
        heatLine.addCoach(coach);
        coach.addHeatLine(heatLine);

        competitionRepo.save(competition);
        entityManager.flush();
        entityManager.clear();
    }

    private CompetitionEntity reloaded() {
        return competitionRepo.findByName(competition.getName());
    }

    @Test
    void everyLevelOfTheGraphIsReadBackWithItsOwnData() {
        var loaded = reloaded();
        var loadedDay = loaded.getDays().get(0);
        var loadedEvent = loadedDay.getEvents().get(0);
        var loadedHeat = loadedEvent.getHeats().get(0);
        var loadedLine = loadedHeat.getHeatLines().get(0);

        assertThat(loaded).usingRecursiveComparison().ignoringFields(METADATA).ignoringFields("days")
                .isEqualTo(competition);
        assertThat(loaded.getDays()).hasSize(1);
        assertThat(loadedDay).usingRecursiveComparison().ignoringFields(METADATA)
                .ignoringFields("competition", "events").isEqualTo(competition.getDays().get(0));
        assertThat(loadedEvent).usingRecursiveComparison().ignoringFields(METADATA)
                .ignoringFields("day", "heats").isEqualTo(competition.getDays().get(0).getEvents().get(0));
        assertThat(loadedHeat).usingRecursiveComparison().ignoringFields(METADATA)
                .ignoringFields("event", "heatLines").isEqualTo(heatLine.getHeat());
        assertThat(loadedLine).usingRecursiveComparison().ignoringFields(METADATA)
                .ignoringFields("heat", "participant", "coaches").isEqualTo(heatLine);
    }

    @Test
    void linksPointBackToTheOwners() {
        var loadedDay = reloaded().getDays().get(0);
        var loadedEvent = loadedDay.getEvents().get(0);
        var loadedHeat = loadedEvent.getHeats().get(0);
        var loadedLine = loadedHeat.getHeatLines().get(0);

        assertThat(loadedDay.getCompetition().getId()).isEqualTo(reloaded().getId());
        assertThat(loadedEvent.getDay().getId()).isEqualTo(loadedDay.getId());
        assertThat(loadedHeat.getEvent().getId()).isEqualTo(loadedEvent.getId());
        assertThat(loadedLine.getHeat().getId()).isEqualTo(loadedHeat.getId());
    }

    @Test
    void heatLineKnowsItsParticipantAndCoachAndTheyKnowTheHeatLine() {
        var loadedLine = reloaded().getDays().get(0).getEvents().get(0).getHeats().get(0).getHeatLines().get(0);

        assertThat(loadedLine.getParticipant()).isEqualTo(participant);
        assertThat(loadedLine.getParticipant().getHeatLines()).extracting(HeatLineEntity::getId)
                .containsExactly(loadedLine.getId());
        assertThat(loadedLine.getCoaches()).extracting(CoachEntity::getName).containsExactly(coach.getName());
        assertThat(loadedLine.getCoaches().get(0).getHeatLines()).extracting(HeatLineEntity::getId)
                .containsExactly(loadedLine.getId());
    }

    @Test
    void competitionIsFoundByItsHeatLine() {
        var loadedLine = reloaded().getDays().get(0).getEvents().get(0).getHeats().get(0).getHeatLines().get(0);

        var found = competitionRepo.findCompetitionByHeatLine(loadedLine.getId());

        assertThat(found).map(CompetitionEntity::getId).contains(reloaded().getId());
    }
}
