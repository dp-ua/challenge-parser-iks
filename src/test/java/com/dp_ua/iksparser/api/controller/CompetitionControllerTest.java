package com.dp_ua.iksparser.api.controller;

import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.DtoTestUtils.competitionDto;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.dp_ua.iksparser.dba.service.CompetitionService;

@ExtendWith(MockitoExtension.class)
class CompetitionControllerTest {

    @Mock
    private CompetitionService competitionService;
    @InjectMocks
    private CompetitionController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void passesFiltersAndPagingToService() throws Exception {
        when(competitionService.getCompetitions("cup", "ACTIVE", 2, 10))
                .thenReturn(new PageImpl<>(List.of(competitionDto(7)), PageRequest.of(0, 5), 1));

        mvc.perform(get("/api/v1/competitions")
                        .param("text", "cup").param("status", "ACTIVE").param("page", "2").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(7));
    }

    @Test
    void returnsCompetitionById() throws Exception {
        var competition = competition(3);
        when(competitionService.findById(3L)).thenReturn(competition);
        when(competitionService.toDTO(competition)).thenReturn(competitionDto(3));

        mvc.perform(get("/api/v1/competitions/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3));
    }

    @Test
    void unknownCompetitionIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/competitions/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsStatuses() throws Exception {
        when(competitionService.getAllStatuses()).thenReturn(List.of("ACTIVE", "FINISHED"));

        mvc.perform(get("/api/v1/competitions/statuses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1]").value("FINISHED"));
    }
}
