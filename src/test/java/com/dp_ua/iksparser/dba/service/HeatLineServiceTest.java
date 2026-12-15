package com.dp_ua.iksparser.dba.service;

import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.dba.dto.HeatLineDto;
import com.dp_ua.iksparser.dba.dto.ParticipantDto;
import com.dp_ua.iksparser.dba.entity.CoachEntity;
import com.dp_ua.iksparser.dba.repo.HeatLineRepo;
import com.dp_ua.iksparser.testdata.HeatTestUtils;

class HeatLineServiceTest {

    private ParticipantService participantService;
    private HeatLineService service;

    @BeforeEach
    void setUp() {
        participantService = mock(ParticipantService.class);
        service = new HeatLineService(mock(HeatLineRepo.class), participantService);
    }

    @Test
    void toDto_usesParticipantDtoAndCoachIds() {
        var ivan = participant(7L);
        var participantDto = new ParticipantDto();
        participantDto.setId(7L);
        when(participantService.toDTO(ivan)).thenReturn(participantDto);
        var line = HeatTestUtils.heatLine(ivan, 3);
        line.setId(21L);
        line.setBib("115");
        var coach = new CoachEntity();
        coach.setId(5L);
        line.addCoach(coach);

        var expected = new HeatLineDto();
        expected.setId(21L);
        expected.setLane("3");
        expected.setBib("115");
        expected.setParticipant(participantDto);
        expected.setCoaches(List.of(5L));

        assertThat(service.toDTO(line)).isEqualTo(expected);
    }
}
