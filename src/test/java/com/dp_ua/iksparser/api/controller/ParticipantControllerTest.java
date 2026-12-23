package com.dp_ua.iksparser.api.controller;

import static com.dp_ua.iksparser.testdata.DtoTestUtils.competitionDto;
import static com.dp_ua.iksparser.testdata.DtoTestUtils.participantDto;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.dba.service.ParticipantService;

@ExtendWith(MockitoExtension.class)
class ParticipantControllerTest {

    @Mock
    private ParticipantService participantService;
    @Mock
    private CompetitionFacade competitionFacade;
    @InjectMocks
    private ParticipantController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void searchSplitsTextIntoNameParts() throws Exception {
        var participant = participant();
        when(participantService.findAllBySurnameAndNameParts(List.of("Viktor", "Pavlik"), 0, 20))
                .thenReturn(new PageImpl<>(List.of(participant), PageRequest.of(0, 5), 1));
        when(participantService.toDTO(participant)).thenReturn(participantDto(1));

        mvc.perform(get("/api/v1/participants").param("text", "Viktor Pavlik"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1));
    }

    @Test
    void searchWithoutTextUsesEmptyParts() throws Exception {
        when(participantService.findAllBySurnameAndNameParts(List.of(), 0, 20))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 5), 0));

        mvc.perform(get("/api/v1/participants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void returnsParticipantById() throws Exception {
        var participant = participant();
        when(participantService.findById(3L)).thenReturn(Optional.of(participant));
        when(participantService.toDTO(participant)).thenReturn(participantDto(3));

        mvc.perform(get("/api/v1/participants/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3));
    }

    @Test
    void unknownParticipantIsNotFound() throws Exception {
        when(participantService.findById(404L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/participants/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listSkipsUnknownIds() throws Exception {
        var participant = participant();
        when(participantService.findById(1L)).thenReturn(Optional.of(participant));
        when(participantService.findById(404L)).thenReturn(Optional.empty());
        when(participantService.toDTO(participant)).thenReturn(participantDto(1));

        mvc.perform(post("/api/v1/participants/list").contentType(MediaType.APPLICATION_JSON).content("[1,404]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void returnsCompetitionsOfParticipant() throws Exception {
        var participant = participant();
        when(participantService.findById(3L)).thenReturn(Optional.of(participant));
        when(competitionFacade.getCompetitionsForParticipant(participant)).thenReturn(List.of(competitionDto(9)));

        mvc.perform(get("/api/v1/participants/3/competitions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(9));
    }

    @Test
    void participantWithoutCompetitionsGetsNoContent() throws Exception {
        var participant = participant();
        when(participantService.findById(3L)).thenReturn(Optional.of(participant));
        when(competitionFacade.getCompetitionsForParticipant(participant)).thenReturn(List.of());

        mvc.perform(get("/api/v1/participants/3/competitions"))
                .andExpect(status().isNoContent());
    }

    @Test
    void competitionsOfUnknownParticipantAreNotFound() throws Exception {
        when(participantService.findById(404L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/participants/404/competitions"))
                .andExpect(status().isNotFound());
    }
}
