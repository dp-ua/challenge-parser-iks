package com.dp_ua.iksparser.dba.repo;

import static org.assertj.core.api.Assertions.assertThat;
import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.DayTestUtils.day;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.dp_ua.iksparser.dba.dto.CityStatistics;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;

@DataJpaTest
class CompetitionRepoCityStatisticsTest {

    @Autowired
    private CompetitionRepo repo;

    private CompetitionEntity saved(String name, String city, boolean withDays) {
        var competition = competition(name, "01.01.2022");
        competition.setCity(city);
        if (withDays) {
            day(1, competition);
            day(2, competition);
        }
        return repo.save(competition);
    }

    @Test
    void countsCompetitionsAndFilledOnesPerCityOnceEvenWithSeveralDays() {
        saved("A", "Київ", true);
        saved("B", "Київ", false);
        saved("C", "Львів", false);
        saved("D", "", true);
        saved("E", null, true);

        var statistics = repo.findCityStatistics();

        assertThat(statistics).containsExactlyInAnyOrder(
                new CityStatistics("Київ", 2, 1),
                new CityStatistics("Львів", 1, 0));
    }
}
