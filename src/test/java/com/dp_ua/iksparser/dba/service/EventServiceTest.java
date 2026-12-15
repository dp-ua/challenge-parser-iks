package com.dp_ua.iksparser.dba.service;

import static com.dp_ua.iksparser.testdata.EventTestUtils.eventWithStartListAndResult;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.dba.dto.EventDto;
import com.dp_ua.iksparser.dba.repo.EventRepo;

class EventServiceTest {

    private final EventService service = new EventService(mock(EventRepo.class));

    @Test
    void toDto_copiesFieldsAndReplacesHeatsWithTheirIds() {
        var event = eventWithStartListAndResult();
        event.setId(4L);
        var firstHeat = heat();
        firstHeat.setId(10L);
        var secondHeat = heat();
        secondHeat.setId(11L);
        event.addHeat(firstHeat);
        event.addHeat(secondHeat);

        var expected = new EventDto();
        expected.setId(4L);
        expected.setTime(event.getTime());
        expected.setEventName(event.getEventName());
        expected.setCategory(event.getCategory());
        expected.setRound(event.getRound());
        expected.setStartListUrl(event.getStartListUrl());
        expected.setResultUrl(event.getResultUrl());
        expected.setHeats(List.of(10L, 11L));

        assertThat(service.toDTO(event)).isEqualTo(expected);
    }
}
