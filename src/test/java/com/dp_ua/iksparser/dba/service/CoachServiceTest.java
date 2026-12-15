package com.dp_ua.iksparser.dba.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.dp_ua.iksparser.dba.dto.CoachDto;
import com.dp_ua.iksparser.dba.entity.CoachEntity;
import com.dp_ua.iksparser.dba.repo.CoachRepo;

class CoachServiceTest {

    private static final String COACH_NAME = "Petrenko I.";

    private CoachRepo repo;
    private CoachService service;

    @BeforeEach
    void setUp() {
        repo = mock(CoachRepo.class);
        service = new CoachService(repo);
    }

    private static CoachEntity coach(long id, String name) {
        var coach = new CoachEntity();
        coach.setId(id);
        coach.setName(name);
        return coach;
    }

    private static CoachDto dto(long id, String name) {
        var dto = new CoachDto();
        dto.setId(id);
        dto.setName(name);
        return dto;
    }

    @Test
    void findByName_unknownName_isNull() {
        when(repo.findAllByName(COACH_NAME)).thenReturn(List.of());

        assertThat(service.findByName(COACH_NAME)).isNull();
    }

    @Test
    @DisplayName("several coaches with one name: the first is used, the duplicate does not break the update")
    void findByName_duplicates_returnsFirst() {
        var first = coach(1, COACH_NAME);
        when(repo.findAllByName(COACH_NAME)).thenReturn(List.of(first, coach(2, COACH_NAME)));

        assertThat(service.findByName(COACH_NAME)).isSameAs(first);
    }

    @Test
    void toDto_copiesIdAndName() {
        assertThat(service.toDto(coach(3, COACH_NAME))).isEqualTo(dto(3, COACH_NAME));
    }

    @Test
    void toDto_ofNull_isNull() {
        assertThat(service.toDto(null)).isNull();
    }

    @Test
    void getCoachesDtoList_skipsUnknownIds() {
        when(repo.findById(1L)).thenReturn(Optional.of(coach(1, COACH_NAME)));
        when(repo.findById(2L)).thenReturn(Optional.empty());

        assertThat(service.getCoachesDtoList(List.of(1L, 2L))).containsExactly(dto(1, COACH_NAME));
    }

    @Test
    void getByNamePartialMatch_nullName_searchesEverything() {
        var pageRequest = PageRequest.of(1, 5);
        when(repo.findByNameContainingIgnoreCase("", pageRequest))
                .thenReturn(new PageImpl<>(List.of(coach(1, COACH_NAME)), pageRequest, 6));

        var page = service.getByNamePartialMatch(null, 1, 5);

        assertThat(page.getContent()).containsExactly(dto(1, COACH_NAME));
        assertThat(page.getTotalElements()).isEqualTo(6);
    }
}
