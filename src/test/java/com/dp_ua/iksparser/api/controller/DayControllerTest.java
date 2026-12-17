package com.dp_ua.iksparser.api.controller;

import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.DayTestUtils.day;
import static com.dp_ua.iksparser.testdata.DtoTestUtils.dayDto;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.dp_ua.iksparser.dba.service.DayService;

@ExtendWith(MockitoExtension.class)
class DayControllerTest {

    @Mock
    private DayService dayService;
    @InjectMocks
    private DayController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void returnsDayById() throws Exception {
        var day = day(1, competition(1));
        when(dayService.findById(4L)).thenReturn(day);
        when(dayService.toDTO(day)).thenReturn(dayDto(4));

        mvc.perform(get("/api/v1/day/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4));
    }

    @Test
    void unknownDayIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/day/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsDaysByIds() throws Exception {
        var day = day(1, competition(1));
        when(dayService.findById(1L)).thenReturn(day);
        when(dayService.convertToDtoList(List.of(day))).thenReturn(List.of(dayDto(1)));

        mvc.perform(post("/api/v1/day/list").contentType(MediaType.APPLICATION_JSON).content("[1]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }
}
