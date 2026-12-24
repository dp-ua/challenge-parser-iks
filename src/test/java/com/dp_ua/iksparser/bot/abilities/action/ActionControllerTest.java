package com.dp_ua.iksparser.bot.abilities.action;

import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.dba.service.ParticipantService;
import com.dp_ua.iksparser.service.JsonReader;

class ActionControllerTest {

    private static final String USER = "100";
    private static final long PARTICIPANT_ID = 5L;
    private static final String SUBSCRIBE = "{\"a\":\"SUB\",\"pi\":\"5\"}";
    private static final String UNSUBSCRIBE = "{\"a\":\"UNS\",\"pi\":\"5\"}";

    private SubscribeFacade subscriptions;
    private ParticipantService participantService;
    private ApplicationEventPublisher publisher;
    private ActionController controller;

    @BeforeEach
    void setUp() {
        subscriptions = mock(SubscribeFacade.class);
        participantService = mock(ParticipantService.class);
        publisher = mock(ApplicationEventPublisher.class);
        controller = new ActionController(new JsonReader(), subscriptions, participantService, publisher);
    }

    @Test
    void getActionType_textWithoutJson_isEmpty() {
        assertThat(controller.getActionType("subscribe")).isEmpty();
    }

    @Test
    void getActionType_readsActionFromArguments() {
        assertThat(controller.getActionType(SUBSCRIBE)).contains(ActionType.SUB);
        assertThat(controller.getActionType(UNSUBSCRIBE)).contains(ActionType.UNS);
    }

    @Test
    void getActionType_jsonWithoutAction_isEmpty() {
        assertThat(controller.getActionType("{\"page\":\"1\"}")).isEmpty();
    }

    @Test
    void getActionType_actionOfAnotherMenu_isEmpty() {
        assertThat(controller.getActionType("{\"a\":\"f+\"}")).isEmpty();
        assertThat(controller.getActionType("{\"a\":\"today\"}")).isEmpty();
    }

    @Test
    void subscribe_subscribesTheUserToTheParticipant() {
        var ivan = participant(PARTICIPANT_ID);
        when(participantService.findById(PARTICIPANT_ID)).thenReturn(Optional.of(ivan));

        controller.performAction(ActionType.SUB, USER, SUBSCRIBE);

        verify(subscriptions).subscribe(USER, ivan);
        verify(subscriptions, never()).unsubscribe(anyString(), any());
    }

    @Test
    void unsubscribe_unsubscribesTheUserFromTheParticipant() {
        var ivan = participant(PARTICIPANT_ID);
        when(participantService.findById(PARTICIPANT_ID)).thenReturn(Optional.of(ivan));

        controller.performAction(ActionType.UNS, USER, UNSUBSCRIBE);

        verify(subscriptions).unsubscribe(USER, ivan);
        verify(subscriptions, never()).subscribe(anyString(), any());
    }

    @Test
    void unknownParticipant_failsAndSubscribesNobody() {
        when(participantService.findById(PARTICIPANT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> controller.performAction(ActionType.SUB, USER, SUBSCRIBE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(String.valueOf(PARTICIPANT_ID));
        verify(subscriptions, never()).subscribe(anyString(), any());
    }

    @Test
    void performIfPresent_performsTheActionOfTheArguments() {
        var ivan = participant(PARTICIPANT_ID);
        when(participantService.findById(PARTICIPANT_ID)).thenReturn(Optional.of(ivan));

        controller.performIfPresent(USER, SUBSCRIBE);

        verify(subscriptions).subscribe(USER, ivan);
        verifyNoInteractions(publisher);
    }

    @Test
    void performIfPresent_withoutAction_doesNothing() {
        controller.performIfPresent(USER, "{\"pg\":\"1\",\"pi\":\"5\"}");

        verifyNoInteractions(subscriptions, participantService, publisher);
    }

    @Test
    void performIfPresent_unknownParticipant_tellsTheUser() {
        when(participantService.findById(PARTICIPANT_ID)).thenReturn(Optional.empty());

        controller.performIfPresent(USER, SUBSCRIBE);

        var captor = ArgumentCaptor.forClass(SendMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        var sent = (SendMessage) captor.getValue().getMessage();
        assertThat(sent.getChatId()).isEqualTo(USER);
        assertThat(sent.getText()).isEqualTo(ActionController.ACTION_FAILED_TEXT);
        verify(subscriptions, never()).subscribe(anyString(), any());
    }

    @Test
    void performIfPresent_unexpectedFailure_isNotHidden() {
        when(participantService.findById(PARTICIPANT_ID)).thenThrow(new IllegalStateException("db is down"));

        assertThatThrownBy(() -> controller.performIfPresent(USER, SUBSCRIBE))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(publisher);
    }
}
