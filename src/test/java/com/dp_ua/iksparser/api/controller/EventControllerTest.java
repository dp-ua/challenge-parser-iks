package com.dp_ua.iksparser.api.controller;

import static com.dp_ua.iksparser.testdata.DtoTestUtils.eventDto;
import static com.dp_ua.iksparser.testdata.EventTestUtils.event;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.dp_ua.iksparser.dba.service.EventService;

@ExtendWith(MockitoExtension.class)
class EventControllerTest {

    @Mock
    private EventService eventService;
    @InjectMocks
    private EventController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void returnsEventById() throws Exception {
        var event = event();
        when(eventService.findById(2L)).thenReturn(event);
        when(eventService.toDTO(event)).thenReturn(eventDto(2));

        mvc.perform(get("/api/v1/event/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
    }

    @Test
    void unknownEventIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/event/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listSkipsUnknownIds() throws Exception {
        var event = event();
        when(eventService.findById(1L)).thenReturn(event);
        when(eventService.toDTO(event)).thenReturn(eventDto(1));

        mvc.perform(post("/api/v1/event/list").contentType(MediaType.APPLICATION_JSON).content("[1,404]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void listOfOnlyUnknownIdsIsNotFound() throws Exception {
        mvc.perform(post("/api/v1/event/list").contentType(MediaType.APPLICATION_JSON).content("[404]"))
                .andExpect(status().isNotFound());
    }
}
