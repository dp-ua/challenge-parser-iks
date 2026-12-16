package com.dp_ua.iksparser.dba.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;

import com.dp_ua.iksparser.dba.dto.CompetitionDto;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.CompetitionStatus;
import com.dp_ua.iksparser.dba.repo.CompetitionRepo;
import com.dp_ua.iksparser.service.PageableService;
import com.dp_ua.iksparser.testdata.CompetitionTestUtils;

/** Search, paging and year range of {@link CompetitionService} over a mocked repository. */
class CompetitionServiceFilterTest {

    private static final String IN_PROGRESS = CompetitionStatus.C_IN_PROGRESS.getName();
    private static final String FINISHED = CompetitionStatus.C_FINISHED.getName();

    private CompetitionRepo repo;
    private CompetitionService service;

    @BeforeEach
    void setUp() {
        repo = mock(CompetitionRepo.class);
        service = new CompetitionService(repo, new PageableService(), mock(DayService.class));
    }

    private static CompetitionEntity competition(long id, String name, String beginDate, String status) {
        var competition = CompetitionTestUtils.competition(id, beginDate, beginDate, status);
        competition.setName(name);
        return competition;
    }

    private void repositoryHas(CompetitionEntity... competitions) {
        // the service sorts the list in place, so it must be mutable
        when(repo.findAll()).thenReturn(new ArrayList<>(List.of(competitions)));
    }

    private static List<Long> ids(Page<CompetitionDto> page) {
        return page.getContent().stream().map(CompetitionDto::getId).toList();
    }

    @Test
    void getCompetitions_isSortedByBeginDateNewestFirst() {
        repositoryHas(competition(1, "Old", "05.03.2021", FINISHED),
                competition(2, "New", "10.01.2024", FINISHED),
                competition(3, "Middle", "20.06.2022", FINISHED));

        assertThat(ids(service.getCompetitions(null, null, 0, 10))).containsExactly(2L, 3L, 1L);
    }

    @Test
    @DisplayName("every word of the text must be in the name, in any order and case")
    void getCompetitions_textFilter_requiresAllWords() {
        repositoryHas(competition(1, "Kyiv Open Championship", "01.01.2024", FINISHED),
                competition(2, "Lviv Open", "02.01.2024", FINISHED),
                competition(3, "Kyiv Cup", "03.01.2024", FINISHED));

        assertThat(ids(service.getCompetitions("open KYIV", null, 0, 10))).containsExactly(1L);
    }

    @Test
    void getCompetitions_statusFilter_keepsMatchingStatuses() {
        repositoryHas(competition(1, "A", "01.01.2024", IN_PROGRESS),
                competition(2, "B", "02.01.2024", FINISHED));

        assertThat(ids(service.getCompetitions(null, FINISHED, 0, 10))).containsExactly(2L);
    }

    @Test
    void getCompetitions_emptyStatus_doesNotFilter() {
        repositoryHas(competition(1, "A", "01.01.2024", IN_PROGRESS),
                competition(2, "B", "02.01.2024", FINISHED));

        assertThat(ids(service.getCompetitions("", "", 0, 10))).containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    @DisplayName("a typed % is not an SQL wildcard here: it matches only literally")
    void getCompetitions_textWithPercent_matchesLiterally() {
        repositoryHas(competition(1, "Cup 100% fun", "01.01.2024", FINISHED),
                competition(2, "Cup 100 fun", "02.01.2024", FINISHED));

        assertThat(ids(service.getCompetitions("100%", null, 0, 10))).containsExactly(1L);
    }

    @Test
    void getCompetitions_pages() {
        repositoryHas(competition(1, "A", "01.01.2021", FINISHED), competition(2, "B", "01.01.2022", FINISHED),
                competition(3, "C", "01.01.2023", FINISHED));

        var secondPage = service.getCompetitions(null, null, 1, 2);

        assertThat(ids(secondPage)).containsExactly(1L);
        assertThat(secondPage.getTotalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("the page that contains the competition closest to the given date is returned")
    void getPagedCompetitionsClosestToDate_findsPageWithClosest() {
        repositoryHas(competition(1, "A", "01.01.2021", FINISHED), competition(2, "B", "01.01.2022", FINISHED),
                competition(3, "C", "01.01.2023", FINISHED), competition(4, "D", "01.01.2024", FINISHED),
                competition(5, "E", "01.01.2025", FINISHED));

        // newest first: 5, 4, 3, 2, 1; the date is near 2022 (index 3), so with page size 2 it is page 1
        var page = service.getPagedCompetitionsClosetToDate(LocalDateTime.of(2022, 2, 1, 12, 0), 2);

        assertThat(page.getNumber()).isEqualTo(1);
        assertThat(page.getContent()).extracting(CompetitionEntity::getId).containsExactly(3L, 2L);
    }

    @Test
    @DisplayName("an empty database gives an empty first page instead of an exception")
    void getPagedCompetitionsClosestToDate_withoutCompetitions_isEmpty() {
        repositoryHas();

        var page = service.getPagedCompetitionsClosetToDate(LocalDateTime.of(2022, 2, 1, 12, 0), 2);

        assertThat(page.getContent()).isEmpty();
    }

    @Test
    @DisplayName("a competition without status is not found by a status filter, others still are")
    void getCompetitions_statusFilter_skipsCompetitionWithoutStatus() {
        repositoryHas(competition(1, "A", "01.01.2024", null),
                competition(2, "B", "02.01.2024", FINISHED));

        assertThat(ids(service.getCompetitions(null, FINISHED, 0, 10))).containsExactly(2L);
    }

    @Test
    void getMinAndMaxYear_usesEarliestAndLatestBeginDate() {
        when(repo.findAllBeginDates()).thenReturn(List.of("05.03.2022", "10.01.2019", "20.06.2024"));

        var range = service.getMinAndMaxYear();

        assertThat(range.getMinYear()).isEqualTo("2019");
        assertThat(range.getMaxYear()).isEqualTo("2024");
    }

    @Test
    void getMinAndMaxYear_withoutCompetitions_hasNoYears() {
        when(repo.findAllBeginDates()).thenReturn(List.of());

        var range = service.getMinAndMaxYear();

        assertThat(range.getMinYear()).isNull();
        assertThat(range.getMaxYear()).isNull();
    }

    @Test
    void getMinAndMaxYear_badDate_namesTheDate() {
        when(repo.findAllBeginDates()).thenReturn(List.of("2022-03-05"));

        assertThatThrownBy(() -> service.getMinAndMaxYear())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("2022-03-05");
    }

    @Test
    void getAllStatuses_listsEveryStatusName() {
        assertThat(service.getAllStatuses()).containsExactly(
                CompetitionStatus.C_CANCELED.getName(), CompetitionStatus.C_PLANED.getName(),
                CompetitionStatus.C_NOT_STARTED.getName(), CompetitionStatus.C_IN_PROGRESS.getName(),
                CompetitionStatus.C_FINISHED.getName());
    }
}
