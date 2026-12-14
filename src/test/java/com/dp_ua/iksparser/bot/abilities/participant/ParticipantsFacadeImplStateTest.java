package com.dp_ua.iksparser.bot.abilities.participant;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.util.ReflectionTestUtils;

import com.dp_ua.iksparser.bot.abilities.StateService;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContainer;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentFactory;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentGenerator;
import com.dp_ua.iksparser.bot.abilities.response.ResponseType;
import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.configuration.ViewProperties;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.service.CompetitionService;
import com.dp_ua.iksparser.dba.service.ParticipantService;
import com.dp_ua.iksparser.service.JsonReader;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

class ParticipantsFacadeImplStateTest {

    private static final String CHAT_ID = "42";

    private StateService stateService;
    private ParticipantsFacadeImpl facade;

    @BeforeEach
    void setUp() {
        stateService = new StateService();
        var participantService = mock(ParticipantService.class);
        var participant = new ParticipantEntity();
        participant.setId(7L);
        when(participantService.findById(7L)).thenReturn(Optional.of(participant));

        var competitionService = mock(CompetitionService.class);
        Page<CompetitionEntity> competitions = new PageImpl<>(java.util.List.of());
        when(competitionService.findCompetitionsByParticipant(any(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt())).thenReturn(competitions);

        var generator = mock(ResponseContentGenerator.class);
        var container = new ResponseContainer("text", new InlineKeyboardMarkup());
        when(generator.getContainer(any(Object[].class))).thenReturn(container);
        var contentFactory = mock(ResponseContentFactory.class);
        when(contentFactory.getContentForResponse(any(ResponseType.class))).thenReturn(generator);

        var viewProperties = new ViewProperties();

        facade = new ParticipantsFacadeImpl();
        ReflectionTestUtils.setField(facade, "viewProperties", viewProperties);
        ReflectionTestUtils.setField(facade, "participantService", participantService);
        ReflectionTestUtils.setField(facade, "subscribeFacade", mock(SubscribeFacade.class));
        ReflectionTestUtils.setField(facade, "competitionService", competitionService);
        ReflectionTestUtils.setField(facade, "contentFactory", contentFactory);
        ReflectionTestUtils.setField(facade, "jSonReader", new JsonReader());
        ReflectionTestUtils.setField(facade, "publisher", mock(ApplicationEventPublisher.class));
        // both the facade and its parent declare a StateService field
        ReflectionTestUtils.setField(facade, ParticipantsFacadeImpl.class, "stateService", stateService, StateService.class);
        ReflectionTestUtils.setField(facade, com.dp_ua.iksparser.bot.abilities.FacadeMethods.class, "stateService",
                stateService, StateService.class);
    }

    @Test
    @DisplayName("participant details keep the surname search armed, so typing a name after paging still searches")
    void participantDetailsKeepSearchState() {
        facade.showParticipantDetails(CHAT_ID, "{\"pg\":\"1\",\"pi\":\"7\"}", 1);

        assertNotNull(stateService.getState(CHAT_ID));
    }
}
