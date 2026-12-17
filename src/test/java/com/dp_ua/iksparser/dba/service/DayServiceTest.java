package com.dp_ua.iksparser.dba.service;

import static com.dp_ua.iksparser.testdata.DayTestUtils.day;
import static com.dp_ua.iksparser.testdata.EventTestUtils.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.dba.dto.DayDto;
import com.dp_ua.iksparser.dba.entity.DayEntity;
import com.dp_ua.iksparser.dba.repo.DayRepo;

class DayServiceTest {

    private DayRepo repo;
    private DayService service;

    @BeforeEach
    void setUp() {
        repo = mock(DayRepo.class);
        service = new DayService(repo);
    }

    private static DayEntity dayWithEvents(int number, long id, long... eventIds) {
        var day = day(number);
        day.setId(id);
        for (var eventId : eventIds) {
            var event = event();
            event.setId(eventId);
            day.addEvent(event);
        }
        return day;
    }

    private static DayDto dto(long id, int number, Long... eventIds) {
        var dto = new DayDto();
        dto.setId(id);
        dto.setDate("0" + number + ".01.2023");
        dto.setDayName("Day " + number);
        dto.setDayNameEn("Day " + number + " EN");
        dto.setEvents(List.of(eventIds));
        return dto;
    }

    @Test
    void toDto_hasDatesNamesAndEventIds() {
        assertThat(service.toDTO(dayWithEvents(2, 4L, 10L, 11L))).isEqualTo(dto(4L, 2, 10L, 11L));
    }

    @Test
    void convertToDtoList_keepsOrder() {
        var days = List.of(dayWithEvents(1, 1L), dayWithEvents(2, 2L, 5L));

        assertThat(service.convertToDtoList(days)).containsExactly(dto(1L, 1), dto(2L, 2, 5L));
    }

    @Test
    void findById_unknownIdGivesNull() {
        when(repo.findById(404L)).thenReturn(Optional.empty());

        assertThat(service.findById(404L)).isNull();
    }
}
