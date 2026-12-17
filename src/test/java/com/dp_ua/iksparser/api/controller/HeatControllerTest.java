package com.dp_ua.iksparser.api.controller;

import static com.dp_ua.iksparser.testdata.DtoTestUtils.heatDto;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heat;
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

import com.dp_ua.iksparser.dba.service.HeatService;

@ExtendWith(MockitoExtension.class)
class HeatControllerTest {

    @Mock
    private HeatService heatService;
    @InjectMocks
    private HeatController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void returnsHeatById() throws Exception {
        var heat = heat();
        when(heatService.findById(2L)).thenReturn(Optional.of(heat));
        when(heatService.toDto(heat)).thenReturn(heatDto(2));

        mvc.perform(get("/api/v1/heat/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
    }

    @Test
    void unknownHeatIsNotFound() throws Exception {
        when(heatService.findById(404L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/heat/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listSkipsUnknownIds() throws Exception {
        var heat = heat();
        when(heatService.findById(1L)).thenReturn(Optional.of(heat));
        when(heatService.findById(404L)).thenReturn(Optional.empty());
        when(heatService.toDto(heat)).thenReturn(heatDto(1));

        mvc.perform(post("/api/v1/heat/list").contentType(MediaType.APPLICATION_JSON).content("[1,404]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void emptyListIsBadRequest() throws Exception {
        mvc.perform(post("/api/v1/heat/list").contentType(MediaType.APPLICATION_JSON).content("[]"))
                .andExpect(status().isBadRequest());
    }
}
