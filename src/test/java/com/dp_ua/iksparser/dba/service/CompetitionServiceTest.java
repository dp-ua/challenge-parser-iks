package com.dp_ua.iksparser.dba.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.Page;

import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import com.dp_ua.iksparser.dba.dto.CompetitionDto;
import com.dp_ua.iksparser.dba.dto.CompetitionFilter;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.repo.CompetitionRepo;
import com.dp_ua.iksparser.dba.repo.DayRepo;
import com.dp_ua.iksparser.service.PageableService;
import com.dp_ua.iksparser.service.SqlPreprocessorService;

@DataJpaTest
class CompetitionServiceTest {

    @Autowired
    private CompetitionService service;

    @Autowired
    private CompetitionRepo repo;

    @BeforeEach
    void setUp() {
        System.out.println("Before each");
        prepareCompetitionRepo();
    }

    @Test
    void shouldLoadCompetition_All() {
        // Act
        var all = service.findAllOrderByBeginDateDesc();

        // Assert
        assertEquals(4, all.spliterator().getExactSizeIfKnown());
    }

    @Test
    void shouldLoadCompetition_FirstPage_Limit2() {
        // Act
        var allCompetitions = service.getCompetitions(null, null, 0, 2);

        // Assert
        assertEquals(2, allCompetitions.getContent().size());
    }

    @Test
    void shouldLoadCompetition_SecondPage_Limit3() {
        // Act
        var allCompetitions = service.getCompetitions(null, null, 1, 3);

        // Assert
        assertEquals(1, allCompetitions.getContent().size());
        assertEquals("Test competition alfa", allCompetitions.getContent().get(0).getName());
    }

    @Test
    void shouldLoadCompetition_OnlyOne_TextInput() {
        // Act
        var allCompetitions = service.getCompetitions("alfa", null, 0, 4);

        // Assert
        assertEquals(1, allCompetitions.getContent().size());
        assertEquals("Test competition alfa", allCompetitions.getContent().get(0).getName());
    }

    @Test
    void shouldLoadCompetitions_Matched_All() {
        // Act
        var allCompetitions = service.getCompetitions("Test", null, 0, 4);
        var content = allCompetitions.getContent();

        // Assert
        assertEquals(4, content.size());
        assertEquals("Test competition delta", content.get(0).getName());
        assertEquals("Test competition gamma", content.get(1).getName());
        assertEquals("Test competition beta", content.get(2).getName());
        assertEquals("Test competition alfa", content.get(3).getName());
    }

    @Test
    void shouldLoadCompetition_OnlyOne_TextInput_IgnoreCase() {
        // Act
        var allCompetitions = service.getCompetitions("Alfa", null, 0, 4);

        // Assert
        assertEquals(1, allCompetitions.getContent().size());
        assertEquals("Test competition alfa", allCompetitions.getContent().get(0).getName());
    }

    @Test
    void shouldLoadCompetition_OnlyOne_TextInputTwoWords_IgnoreCase() {
        // Act
        var allCompetitions = service.getCompetitions("Alfa test", null, 0, 4);

        // Assert
        assertEquals(1, allCompetitions.getContent().size());
        assertEquals("Test competition alfa", allCompetitions.getContent().get(0).getName());
    }

    @Test
    void pageClosestToDateHoldsTheCompetitionWithTheNearestBeginDate() {
        var page = service.getPagedCompetitionsClosetToDate(LocalDateTime.of(2022, 3, 1, 12, 0), 1, CompetitionFilter.NONE);

        assertEquals(2, page.getNumber());
        assertEquals("Test competition beta", page.getContent().get(0).getName());
    }

    @Test
    void pageClosestToDateUsesThePageSizeToFindThePage() {
        var page = service.getPagedCompetitionsClosetToDate(LocalDateTime.of(2022, 3, 1, 12, 0), 2, CompetitionFilter.NONE);

        assertEquals(1, page.getNumber());
        assertEquals(2, page.getContent().size());
    }

    @Test
    void pageClosestToDateOfEmptyBaseIsTheFirstEmptyPage() {
        repo.deleteAll();

        var page = service.getPagedCompetitionsClosetToDate(LocalDateTime.of(2022, 3, 1, 12, 0), 2, CompetitionFilter.NONE);

        assertEquals(0, page.getNumber());
        assertEquals(0, page.getContent().size());
    }

    @Test
    void citiesAreDistinctWithoutEmptyOnes() {
        repo.save(inCity(competition("In Kyiv 1", "01.02.2021"), "Київ"));
        repo.save(inCity(competition("In Kyiv 2", "01.03.2021"), "Київ"));
        repo.save(inCity(competition("In Lviv", "01.04.2021"), "Львів"));
        repo.save(inCity(competition("Nowhere", "01.05.2021"), ""));

        assertThat(service.getCities()).containsExactly("Київ", "Львів");
    }

    private static CompetitionEntity inCity(CompetitionEntity competition, String city) {
        competition.setCity(city);
        return competition;
    }

    private void prepareCompetitionRepo() {
        repo.save(competition("Test competition alfa", "01.01.2021"));
        repo.save(competition("Test competition beta", "01.01.2022"));
        repo.save(competition("Test competition gamma", "01.01.2023"));
        repo.save(competition("Test competition delta", "01.01.2024"));
    }

    @TestConfiguration
    static class CompetitionServiceTestContextConfiguration {

        @Bean
        public DayService dayService() {
            // ✅ Создаем мок напрямую через Mockito
            var dayRepo = mock(DayRepo.class);
            return new DayService(dayRepo);
        }

        @Bean
        public SqlPreprocessorService sqlPreprocessorService() {
            return new SqlPreprocessorService();
        }

        @Bean
        public CompetitionService competitionService(CompetitionRepo repo,
                                                     PageableService pageableService,
                                                     DayService dayService) {
            return new CompetitionService(repo, pageableService, dayService);
        }

        @Bean
        public PageableService pageableService() {
            return new PageableService();
        }

    }

}
