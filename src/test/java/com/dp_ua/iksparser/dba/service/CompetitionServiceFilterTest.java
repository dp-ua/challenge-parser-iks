package com.dp_ua.iksparser.dba.service;

import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.dp_ua.iksparser.dba.dto.CompetitionDto;
import com.dp_ua.iksparser.dba.dto.CompetitionFilter;
import com.dp_ua.iksparser.dba.dto.CompetitionFilter.FilledMode;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.CompetitionStatus;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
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
        service = new CompetitionService(repo, new PageableService(), mock(DayService.class), mock(CompetitionDaysCleaner.class));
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
        var page = service.getPagedCompetitionsClosetToDate(LocalDateTime.of(2022, 2, 1, 12, 0), 2, CompetitionFilter.NONE);

        assertThat(page.getNumber()).isEqualTo(1);
        assertThat(page.getContent()).extracting(CompetitionEntity::getId).containsExactly(3L, 2L);
    }

    @Test
    @DisplayName("an empty database gives an empty first page instead of an exception")
    void getPagedCompetitionsClosestToDate_withoutCompetitions_isEmpty() {
        repositoryHas();

        var page = service.getPagedCompetitionsClosetToDate(LocalDateTime.of(2022, 2, 1, 12, 0), 2, CompetitionFilter.NONE);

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

    private static CompetitionEntity competitionIn(long id, String city, String beginDate) {
        var competition = competition(id, "C" + id, beginDate, FINISHED);
        competition.setCity(city);
        return competition;
    }

    private static final CompetitionFilter ANY_FILLED = CompetitionFilter.NONE;

    @Test
    @DisplayName("city filter keeps only competitions of that city, newest first")
    void findFiltered_byCity() {
        repositoryHas(competitionIn(1, "Київ", "01.01.2021"), competitionIn(2, "Львів", "01.01.2022"),
                competitionIn(3, "Київ", "01.01.2023"));

        var found = service.findFiltered(new CompetitionFilter("Київ", 0, 0, FilledMode.ALL));

        assertThat(found).extracting(CompetitionEntity::getId).containsExactly(3L, 1L);
    }

    @Test
    @DisplayName("month filter takes the month of the begin date in any year")
    void findFiltered_byMonth() {
        repositoryHas(competitionIn(1, "Київ", "10.05.2021"), competitionIn(2, "Київ", "10.06.2022"),
                competitionIn(3, "Київ", "31.05.2023"));

        var found = service.findFiltered(new CompetitionFilter(null, 5, 0, FilledMode.ALL));

        assertThat(found).extracting(CompetitionEntity::getId).containsExactly(3L, 1L);
    }

    @Test
    @DisplayName("year filter takes the year of the begin date; month without a year takes that month of every year")
    void findFiltered_byYearAndMonth() {
        repositoryHas(competitionIn(1, "Київ", "10.12.2021"), competitionIn(2, "Київ", "10.12.2022"),
                competitionIn(3, "Київ", "10.06.2022"), competitionIn(4, "Київ", "10.12.2023"));

        assertThat(service.findFiltered(new CompetitionFilter(null, 12, 2022, FilledMode.ALL)))
                .extracting(CompetitionEntity::getId).containsExactly(2L);
        assertThat(service.findFiltered(new CompetitionFilter(null, 12, 0, FilledMode.ALL)))
                .extracting(CompetitionEntity::getId).containsExactly(4L, 2L, 1L);
        assertThat(service.findFiltered(new CompetitionFilter(null, 0, 2022, FilledMode.ALL)))
                .extracting(CompetitionEntity::getId).containsExactly(2L, 3L);
    }

    @Test
    @DisplayName("filled filter splits competitions by the ids that have loaded days")
    void findFiltered_byFilledMode() {
        repositoryHas(competitionIn(1, "Київ", "01.01.2021"), competitionIn(2, "Київ", "01.01.2022"));
        when(repo.findAllFilledIds()).thenReturn(List.of(2L));

        assertThat(service.findFiltered(new CompetitionFilter(null, 0, 0, FilledMode.FILLED)))
                .extracting(CompetitionEntity::getId).containsExactly(2L);
        assertThat(service.findFiltered(new CompetitionFilter(null, 0, 0, FilledMode.NOT_FILLED)))
                .extracting(CompetitionEntity::getId).containsExactly(1L);
        assertThat(service.findFiltered(ANY_FILLED)).hasSize(2);
    }

    @Test
    void findFiltered_filtersAreCombined() {
        repositoryHas(competitionIn(1, "Київ", "01.05.2021"), competitionIn(2, "Львів", "01.05.2022"),
                competitionIn(3, "Київ", "01.06.2023"), competitionIn(4, "Київ", "01.05.2024"));
        when(repo.findAllFilledIds()).thenReturn(List.of(4L));

        var found = service.findFiltered(new CompetitionFilter("Київ", 5, 0, FilledMode.FILLED));

        assertThat(found).extracting(CompetitionEntity::getId).containsExactly(4L);
    }

    @Test
    @DisplayName("the page closest to the date is searched inside the filtered list")
    void closestPageIsFoundInsideFilteredList() {
        repositoryHas(competitionIn(1, "Київ", "01.01.2021"), competitionIn(2, "Львів", "01.01.2022"),
                competitionIn(3, "Київ", "01.01.2023"), competitionIn(4, "Львів", "01.01.2024"),
                competitionIn(5, "Київ", "01.01.2025"));

        // Kyiv only, newest first: 5, 3, 1; the date is near 2021, so with page size 1 it is page 2
        var page = service.getPagedCompetitionsClosetToDate(LocalDateTime.of(2021, 3, 1, 12, 0), 1,
                new CompetitionFilter("Київ", 0, 0, FilledMode.ALL));

        assertThat(page.getNumber()).isEqualTo(2);
        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent()).extracting(CompetitionEntity::getId).containsExactly(1L);
    }

    @Test
    void filterWithoutMatchesGivesEmptyPage() {
        repositoryHas(competitionIn(1, "Київ", "01.01.2021"));

        var page = service.getPagedCompetitionsClosetToDate(LocalDateTime.of(2021, 3, 1, 12, 0), 3,
                new CompetitionFilter("Одеса", 0, 0, FilledMode.ALL));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getNumber()).isZero();
    }

    @Test
    @DisplayName("a numbered page is cut from the filtered list, the total counts only the filtered competitions")
    void getPagedCompetitions_cutsThePageFromTheFilteredList() {
        repositoryHas(competitionIn(1, "Київ", "01.01.2021"), competitionIn(2, "Львів", "01.01.2022"),
                competitionIn(3, "Київ", "01.01.2023"), competitionIn(4, "Київ", "01.01.2024"));

        var page = service.getPagedCompetitions(1, 2, new CompetitionFilter("Київ", 0, 0, FilledMode.ALL));

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getContent()).extracting(CompetitionEntity::getId).containsExactly(1L);
    }

    @Test
    void findById_ofUnknownCompetitionIsNull() {
        when(repo.findById(7L)).thenReturn(Optional.empty());

        assertThat(service.findById(7L)).isNull();
    }

    @Test
    void findById_returnsTheCompetition() {
        var competition = competitionIn(7, "Київ", "01.01.2021");
        when(repo.findById(7L)).thenReturn(Optional.of(competition));

        assertThat(service.findById(7L)).isSameAs(competition);
    }

    @Test
    void delete_removesTheCompetitionFromTheRepository() {
        var competition = competitionIn(7, "Київ", "01.01.2021");

        service.delete(competition);

        verify(repo).delete(competition);
    }

    @Test
    void competitionsOfParticipantAreAskedPageByPage() {
        var participant = participant(3);
        var expected = new PageImpl<>(List.of(competitionIn(1, "Київ", "01.01.2021")));
        when(repo.findCompetitionsByParticipant(eq(3L), any(Pageable.class))).thenReturn(expected);

        assertThat(service.findCompetitionsByParticipant(participant, 0, 5)).isSameAs(expected);
    }

    @Test
    void competitionOfHeatLineIsFoundByTheHeatLineId() {
        var heatLine = mock(HeatLineEntity.class);
        when(heatLine.getId()).thenReturn(9L);
        var competition = competitionIn(1, "Київ", "01.01.2021");
        when(repo.findCompetitionByHeatLine(9L)).thenReturn(Optional.of(competition));

        assertThat(service.getCompetitionByHeatLine(heatLine)).contains(competition);
    }

    @Test
    void findAllOrderByUpdated_asksTheRepository() {
        var competition = competitionIn(1, "Київ", "01.01.2021");
        when(repo.findAllByOrderByUpdated()).thenReturn(List.of(competition));

        assertThat(service.findAllOrderByUpdated()).containsExactly(competition);
    }

    @Test
    void filledCompetitionsComeFromTheRepository() {
        var competition = competitionIn(1, "Київ", "01.01.2021");
        when(repo.findAllWithFilledDays()).thenReturn(List.of(competition));

        assertThat(service.getFilledCompetitions()).containsExactly(competition);
    }

    @Test
    void competitionsWithNotFilledEventsComeFromTheRepository() {
        var competition = competitionIn(1, "Київ", "01.01.2021");
        when(repo.findAllWithNotFilledEvents()).thenReturn(List.of(competition));

        assertThat(service.findCompetitionsWithNotFilledEvents()).containsExactly(competition);
    }

    @Test
    void saveAndFindByNameGoThroughTheRepository() {
        var competition = competitionIn(1, "Київ", "01.01.2021");
        when(repo.save(competition)).thenReturn(competition);
        when(repo.findByName("C1")).thenReturn(competition);

        assertThat(service.save(competition)).isSameAs(competition);
        assertThat(service.findByName("C1")).isSameAs(competition);
    }

    @Test
    @DisplayName("several saved competitions with the same name and dates: the one with an url is updated")
    void saveOrUpdate_amongDuplicatesUpdatesTheOneWithUrl() {
        var withoutUrl = CompetitionTestUtils.competitionWithUrl("");
        var withUrl = CompetitionTestUtils.competition(2);
        var parsed = CompetitionTestUtils.competition("Test competition", "01.01.2021", "02.01.2021", "https://new.example/c");
        when(repo.save(any(CompetitionEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(repo.findByNameAndBeginDateAndEndDate(any(), any(), any())).thenReturn(List.of(withoutUrl, withUrl));

        service.saveOrUpdate(parsed);

        verify(repo).save(withUrl);
        assertThat(withUrl.getUrl()).isEqualTo("https://new.example/c");
    }

    @Test
    @DisplayName("a changed url of a competition that has no days has nothing to clear and is simply saved")
    void saveOrUpdate_urlChangeWithoutDaysJustSaves() {
        var existing = CompetitionTestUtils.competition(2);
        var parsed = CompetitionTestUtils.competition("Test competition", "01.01.2021", "02.01.2021", "https://new.example/c");
        when(repo.save(any(CompetitionEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(repo.findByNameAndBeginDateAndEndDate(any(), any(), any())).thenReturn(List.of(existing));

        service.saveOrUpdate(parsed);

        verify(repo).save(existing);
        assertThat(existing.getUrl()).isEqualTo("https://new.example/c");
    }
}
