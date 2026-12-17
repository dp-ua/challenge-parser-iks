package com.dp_ua.iksparser.api.controller;

import static com.dp_ua.iksparser.testdata.DtoTestUtils.heatLineDto;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatLine;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.dp_ua.iksparser.dba.service.HeatLineService;

@ExtendWith(MockitoExtension.class)
class HeatLineControllerTest {

    @Mock
    private HeatLineService heatLineService;
    @InjectMocks
    private HeatLineController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void returnsHeatLineById() throws Exception {
        var line = heatLine(participant(), 1);
        when(heatLineService.findById(2L)).thenReturn(Optional.of(line));
        when(heatLineService.toDTO(line)).thenReturn(heatLineDto(2));

        mvc.perform(get("/api/v1/heat-line/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
    }

    @Test
    void unknownHeatLineIsNotFound() throws Exception {
        when(heatLineService.findById(404L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/heat-line/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listSkipsUnknownIds() throws Exception {
        var line = heatLine(participant(), 1);
        when(heatLineService.findById(1L)).thenReturn(Optional.of(line));
        when(heatLineService.findById(404L)).thenReturn(Optional.empty());
        when(heatLineService.toDTO(line)).thenReturn(heatLineDto(1));

        mvc.perform(post("/api/v1/heat-line/list").contentType(MediaType.APPLICATION_JSON).content("[1,404]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void emptyListIsBadRequest() throws Exception {
        mvc.perform(post("/api/v1/heat-line/list").contentType(MediaType.APPLICATION_JSON).content("[]"))
                .andExpect(status().isBadRequest());
    }
}
