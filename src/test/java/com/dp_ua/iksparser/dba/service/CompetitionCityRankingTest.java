package com.dp_ua.iksparser.dba.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.dba.dto.CityStatistics;
import com.dp_ua.iksparser.dba.repo.CompetitionRepo;

class CompetitionCityRankingTest {

    private static final Instant NOW = Instant.parse("2026-12-23T10:00:00Z");

    private CompetitionRepo repo;
    private CompetitionCityRanking ranking;

    @BeforeEach
    void setUp() {
        repo = mock(CompetitionRepo.class);
        ranking = new CompetitionCityRanking(repo);
    }

    @Test
    @DisplayName("more filled competitions first, then more competitions in total, then the Ukrainian alphabet")
    void citiesAreOrderedByFilledThenTotalThenName() {
        when(repo.findCityStatistics()).thenReturn(List.of(
                new CityStatistics("Харків", 10, 1),
                new CityStatistics("Київ", 5, 4),
                new CityStatistics("Одеса", 8, 4),
                new CityStatistics("Дніпро", 8, 4),
                new CityStatistics("Івано-Франківськ", 2, 0),
                new CityStatistics("Ужгород", 1, 0)));

        assertThat(ranking.getCities(NOW)).containsExactly(
                "Дніпро", "Одеса", "Київ", "Харків", "Івано-Франківськ", "Ужгород");
    }

    @Test
    @DisplayName("the list is remembered for ten minutes, then built again so a new city appears")
    void listIsRebuiltWhenTheRememberedOneIsOld() {
        when(repo.findCityStatistics()).thenReturn(List.of(new CityStatistics("Київ", 1, 1)));

        ranking.getCities(NOW);
        ranking.getCities(NOW.plus(Duration.ofMinutes(9)));
        verify(repo, times(1)).findCityStatistics();

        when(repo.findCityStatistics()).thenReturn(
                List.of(new CityStatistics("Київ", 1, 1), new CityStatistics("Львів", 3, 3)));

        assertThat(ranking.getCities(NOW.plus(Duration.ofMinutes(11)))).containsExactly("Львів", "Київ");
    }

    @Test
    void withoutCompetitionsThereAreNoCities() {
        when(repo.findCityStatistics()).thenReturn(List.of());

        assertThat(ranking.getCities(NOW)).isEmpty();
    }
}
