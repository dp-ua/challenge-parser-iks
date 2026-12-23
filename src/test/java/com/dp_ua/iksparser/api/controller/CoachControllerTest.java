package com.dp_ua.iksparser.api.controller;

import static com.dp_ua.iksparser.testdata.CoachTestUtils.COACH_NAME;
import static com.dp_ua.iksparser.testdata.DtoTestUtils.coachDto;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.dp_ua.iksparser.dba.service.CoachService;

@ExtendWith(MockitoExtension.class)
class CoachControllerTest {

    @Mock
    private CoachService coachService;
    @InjectMocks
    private CoachController controller;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void returnsCoachById() throws Exception {
        when(coachService.getCoachDto(5L)).thenReturn(coachDto(5, COACH_NAME));

        mvc.perform(get("/api/v1/coaches/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.name").value(COACH_NAME));
    }

    @Test
    void unknownCoachIsNotFound() throws Exception {
        mvc.perform(get("/api/v1/coaches/404"))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsCoachesByIds() throws Exception {
        when(coachService.getCoachesDtoList(List.of(1L, 2L)))
                .thenReturn(List.of(coachDto(1, "A"), coachDto(2, "B")));

        mvc.perform(post("/api/v1/coaches/list").contentType(MediaType.APPLICATION_JSON).content("[1,2]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].name").value("B"));
    }

    @Test
    void searchesCoachesByNamePart() throws Exception {
        when(coachService.getByNamePartialMatch("petr", 1, 5))
                .thenReturn(new PageImpl<>(List.of(coachDto(1, COACH_NAME)), PageRequest.of(1, 5), 6));

        mvc.perform(get("/api/v1/coaches").param("text", "petr").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value(COACH_NAME));
    }
}
