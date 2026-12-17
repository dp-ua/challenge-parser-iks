package com.dp_ua.iksparser.testdata;

import com.dp_ua.iksparser.dba.dto.CoachDto;
import com.dp_ua.iksparser.dba.dto.CompetitionDto;
import com.dp_ua.iksparser.dba.dto.DayDto;
import com.dp_ua.iksparser.dba.dto.EventDto;
import com.dp_ua.iksparser.dba.dto.HeatDto;
import com.dp_ua.iksparser.dba.dto.HeatLineDto;
import com.dp_ua.iksparser.dba.dto.ParticipantDto;

/** Factories of REST DTOs for controller tests: only the id (and the name for coaches) is set. */
public final class DtoTestUtils {

    private DtoTestUtils() {
    }

    public static CoachDto coachDto(long id, String name) {
        var dto = new CoachDto();
        dto.setId(id);
        dto.setName(name);
        return dto;
    }

    public static CompetitionDto competitionDto(long id) {
        var dto = new CompetitionDto();
        dto.setId(id);
        return dto;
    }

    public static DayDto dayDto(long id) {
        var dto = new DayDto();
        dto.setId(id);
        return dto;
    }

    public static EventDto eventDto(long id) {
        var dto = new EventDto();
        dto.setId(id);
        return dto;
    }

    public static HeatDto heatDto(long id) {
        var dto = new HeatDto();
        dto.setId(id);
        return dto;
    }

    public static HeatLineDto heatLineDto(long id) {
        var dto = new HeatLineDto();
        dto.setId(id);
        return dto;
    }

    public static ParticipantDto participantDto(long id) {
        var dto = new ParticipantDto();
        dto.setId(id);
        return dto;
    }
}
