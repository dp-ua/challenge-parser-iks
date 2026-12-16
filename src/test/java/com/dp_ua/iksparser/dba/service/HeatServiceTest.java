package com.dp_ua.iksparser.dba.service;

import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.dba.dto.HeatDto;
import com.dp_ua.iksparser.dba.repo.HeatRepo;
import com.dp_ua.iksparser.testdata.HeatTestUtils;

class HeatServiceTest {

    private final HeatService service = new HeatService(mock(HeatRepo.class));

    @Test
    void toDto_hasNameAndIdsOfHeatLinesInLaneOrder() {
        var heat = HeatTestUtils.heatOf(participant(1L), participant(2L));
        heat.setId(9L);
        heat.getHeatLines().get(0).setId(31L);
        heat.getHeatLines().get(1).setId(32L);

        var expected = new HeatDto();
        expected.setId(9L);
        expected.setName(HeatTestUtils.HEAT_NAME);
        expected.setHeatLines(List.of(31L, 32L));

        assertThat(service.toDto(heat)).isEqualTo(expected);
    }
}
