package com.dp_ua.iksparser.bot.abilities.participant;

import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.util.ReflectionTestUtils;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

import com.dp_ua.iksparser.bot.abilities.FacadeMethods;
import com.dp_ua.iksparser.bot.abilities.StateService;
import com.dp_ua.iksparser.bot.abilities.infoview.ParticipantView;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContainer;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentFactory;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentGenerator;
import com.dp_ua.iksparser.bot.abilities.response.ResponseType;
import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.command.impl.participants.CommandShowFindAllParticipants;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.configuration.ViewProperties;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.service.CompetitionService;
import com.dp_ua.iksparser.dba.service.ParticipantService;
import com.dp_ua.iksparser.service.JsonReader;

class ParticipantsFacadeImplTest {

    private static final String CHAT_ID = "42";
    private static final String SCREEN_TEXT = "screen text";
    private static final int EDIT_MESSAGE_ID = 77;

    private StateService stateService;
    private ParticipantService participantService;
    private ApplicationEventPublisher publisher;
    private ResponseContentFactory contentFactory;
    private ResponseContentGenerator generator;
    private ParticipantView participantView;
    private ParticipantsFacadeImpl facade;

    @BeforeEach
    void setUp() {
        stateService = new StateService();
        participantService = mock(ParticipantService.class);
        when(participantService.findById(7L)).thenReturn(Optional.of(participant(7L)));

        var competitionService = mock(CompetitionService.class);
        Page<CompetitionEntity> competitions = new PageImpl<>(List.of());
        when(competitionService.findCompetitionsByParticipant(any(), anyInt(), anyInt())).thenReturn(competitions);

        generator = mock(ResponseContentGenerator.class);
        var container = new ResponseContainer(SCREEN_TEXT, new InlineKeyboardMarkup(new ArrayList<>()));
        when(generator.getContainer(any(Object[].class))).thenReturn(container);
        contentFactory = mock(ResponseContentFactory.class);
        when(contentFactory.getContentForResponse(any(ResponseType.class))).thenReturn(generator);

        publisher = mock(ApplicationEventPublisher.class);
        participantView = mock(ParticipantView.class);

        facade = new ParticipantsFacadeImpl();
        ReflectionTestUtils.setField(facade, "viewProperties", new ViewProperties());
        ReflectionTestUtils.setField(facade, "participantService", participantService);
        ReflectionTestUtils.setField(facade, "subscribeFacade", mock(SubscribeFacade.class));
        ReflectionTestUtils.setField(facade, "participantView", participantView);
        ReflectionTestUtils.setField(facade, "competitionService", competitionService);
        ReflectionTestUtils.setField(facade, "contentFactory", contentFactory);
        ReflectionTestUtils.setField(facade, "jSonReader", new JsonReader());
        ReflectionTestUtils.setField(facade, "publisher", publisher);
        // both the facade and its parent declare a StateService field
        ReflectionTestUtils.setField(facade, ParticipantsFacadeImpl.class, "stateService", stateService, StateService.class);
        ReflectionTestUtils.setField(facade, FacadeMethods.class, "stateService", stateService, StateService.class);
    }

    private SendMessageEvent publishedEvent() {
        var captor = ArgumentCaptor.forClass(SendMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        return captor.getValue();
    }

    @Test
    void infoAboutParticipants_isBuiltFromTheCount() {
        when(participantService.getCount()).thenReturn(1234L);
        when(participantView.participantsInfo(1234L)).thenReturn("1234 participants");

        assertThat(facade.getInfoAboutParticipants()).isEqualTo("1234 participants");
    }

    @Test
    @DisplayName("participant details keep the surname search armed, so typing a name after paging still searches")
    void participantDetailsKeepSearchState() {
        facade.showParticipantDetails(CHAT_ID, "{\"pg\":\"1\",\"pi\":\"7\"}", 1);

        assertThat(stateService.getState(CHAT_ID)).isNotNull();
    }

    @Test
    void unknownParticipantDetails_sendNothing() {
        facade.showParticipantDetails(CHAT_ID, "{\"pg\":\"1\",\"pi\":\"999\"}", 1);

        verify(publisher, never()).publishEvent(any(SendMessageEvent.class));
    }

    @Test
    @DisplayName("main participants screen is a new message and arms the surname search")
    void showParticipants_sendsNewMessageAndArmsSearch() {
        facade.showParticipants(CHAT_ID, 0, null);

        var event = publishedEvent();
        assertThat(event.getMsgType()).isEqualTo(SendMessageEvent.MsgType.SEND_MESSAGE);
        var message = (SendMessage) event.getMessage();
        assertThat(message.getChatId()).isEqualTo(CHAT_ID);
        assertThat(message.getText()).isEqualTo(SCREEN_TEXT);
        assertThat(stateService.getState(CHAT_ID)).isEqualTo(CommandShowFindAllParticipants.getStateText(0));
    }

    @Test
    void showParticipants_withMessageId_editsTheMessage() {
        facade.showParticipants(CHAT_ID, 0, EDIT_MESSAGE_ID);

        var event = publishedEvent();
        assertThat(event.getMsgType()).isEqualTo(SendMessageEvent.MsgType.EDIT_MESSAGE);
        assertThat(((EditMessageText) event.getMessage()).getMessageId()).isEqualTo(EDIT_MESSAGE_ID);
    }

    @Test
    void showParticipants_withoutContent_failsWithMessage() {
        when(contentFactory.getContentForResponse(ResponseType.PARTICIPANTS_VIEW_MAIN)).thenReturn(null);

        assertThatThrownBy(() -> facade.showParticipants(CHAT_ID, 0, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("PARTICIPANTS_VIEW_MAIN");
        verify(publisher, never()).publishEvent(any(SendMessageEvent.class));
    }

    @Test
    @DisplayName("search page is looked up by the typed text with the configured page size")
    void showFindAll_searchesBySurnameAndNameParts() {
        List<ParticipantEntity> found = List.of(participant("Ivan", "Petrenko"));
        Page<ParticipantEntity> page = new PageImpl<>(found);
        when(participantService.findAllBySurnameAndNameParts(List.of("Petrenko"), 2, new ViewProperties().getParticipants().getPageSize()))
                .thenReturn(page);

        facade.showFindAllParticipants(CHAT_ID, "{\"pg\":\"2\",\"sh\":\"Petrenko\"}", null);

        verify(generator).getContainer(page, "Petrenko");
        var message = (SendMessage) publishedEvent().getMessage();
        assertThat(message.getText()).isEqualTo(SCREEN_TEXT);
    }

    @Test
    void showFindAll_negativePage_isShownAsFirstPage() {
        facade.showFindAllParticipants(CHAT_ID, "{\"pg\":\"-1\",\"sh\":\"Petrenko\"}", null);

        verify(participantService).findAllBySurnameAndNameParts(List.of("Petrenko"), 0,
                new ViewProperties().getParticipants().getPageSize());
    }

    @Test
    void showFindAll_addsBackButtonAndKeepsSearchArmed() {
        facade.showFindAllParticipants(CHAT_ID, "{\"pg\":\"0\",\"sh\":\"Petrenko\"}", null);

        var keyboard = ((SendMessage) publishedEvent().getMessage()).getReplyMarkup();
        assertThat(((InlineKeyboardMarkup) keyboard).getKeyboard()).hasSize(1);
        assertThat(stateService.getState(CHAT_ID)).isEqualTo(CommandShowFindAllParticipants.getStateText(0));
    }

    @Test
    void showFindAll_withoutContent_failsWithMessage() {
        when(contentFactory.getContentForResponse(ResponseType.SHOW_ALL_PARTICIPANTS)).thenReturn(null);

        assertThatThrownBy(() -> facade.showFindAllParticipants(CHAT_ID, "{\"pg\":\"0\",\"sh\":\"Petrenko\"}", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SHOW_ALL_PARTICIPANTS");
    }
}
