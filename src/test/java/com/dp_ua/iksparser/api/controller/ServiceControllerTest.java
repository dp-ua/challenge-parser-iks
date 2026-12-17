package com.dp_ua.iksparser.api.controller;

import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.EventTestUtils.event;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.dba.service.CompetitionService;
import com.dp_ua.iksparser.dba.service.EventService;
import com.dp_ua.iksparser.exception.ExceptionType;
import com.dp_ua.iksparser.exception.ParsingException;
import com.dp_ua.iksparser.service.CompetitionUpdateQueue;

@ExtendWith(MockitoExtension.class)
class ServiceControllerTest {

    @Mock
    private CompetitionService competitionService;
    @Mock
    private EventService eventService;
    @Mock
    private CompetitionFacade competitionFacade;
    @Mock
    private CompetitionUpdateQueue updateQueue;
    @InjectMocks
    private ServiceController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void deletesEvent() throws Exception {
        var event = event();
        when(eventService.findById(5L)).thenReturn(event);

        mvc.perform(delete("/api/v1/event/5"))
                .andExpect(status().isOk())
                .andExpect(content().string("Event deleted. id:5"));

        verify(eventService).delete(event);
    }

    @Test
    void deletingUnknownEventIsNotFound() throws Exception {
        mvc.perform(delete("/api/v1/event/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updatesCompetitionListForGivenYear() throws Exception {
        mvc.perform(get("/api/v1/competition/update").param("year", "2023"))
                .andExpect(status().isOk());

        verify(competitionFacade).updateCompetitionsList(2023);
    }

    @Test
    void parsingFailureOfCompetitionListIsBadRequest() throws Exception {
        doThrow(new ParsingException("bad page", ExceptionType.EMPTY_URL)).when(competitionFacade).updateCompetitionsList(anyInt());

        mvc.perform(get("/api/v1/competition/update").param("year", "2023"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void queuesUpdateOfCompetition() throws Exception {
        when(competitionService.findById(8L)).thenReturn(competition(8));

        mvc.perform(get("/api/v1/competition/update/8"))
                .andExpect(status().isOk());

        verify(updateQueue).requestUpdate(8L);
    }

    @Test
    void competitionWithPdfUrlIsNotQueued() throws Exception {
        var competition = competition(8);
        competition.setUrl("https://example.com/protocol.pdf");
        when(competitionService.findById(8L)).thenReturn(competition);

        mvc.perform(get("/api/v1/competition/update/8"))
                .andExpect(status().isOk());

        verify(updateQueue, never()).requestUpdate(8L);
    }

    @Test
    void updatingUnknownCompetitionIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/competition/update/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsFullCompetition() throws Exception {
        when(competitionService.findById(8L)).thenReturn(competition(8));

        mvc.perform(get("/api/v1/competition/full/8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(8));
    }

    @Test
    void unknownFullCompetitionIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/competition/full/404"))
                .andExpect(status().isNotFound());
    }
}
