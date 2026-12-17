package com.dp_ua.iksparser.bot.abilities;

import static com.dp_ua.iksparser.bot.abilities.response.ResponseType.MENU;
import static com.dp_ua.iksparser.bot.abilities.response.ResponseType.START;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;

import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.bot.abilities.participant.ParticipantFacade;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContainer;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentFactory;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentGenerator;
import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;

@ExtendWith(MockitoExtension.class)
class MainFacadeImplTest {

    private static final String CHAT = "100";

    @Mock
    private CompetitionFacade competitionFacade;
    @Mock
    private SubscribeFacade subscribeFacade;
    @Mock
    private ParticipantFacade participantFacade;
    @Mock
    private ApplicationEventPublisher publisher;
    @Mock
    private ResponseContentFactory responseContentFactory;
    @Mock
    private ResponseContentGenerator generator;
    @InjectMocks
    private MainFacadeImpl facade;

    private SendMessageEvent publishedEvent() {
        var captor = ArgumentCaptor.forClass(SendMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        return captor.getValue();
    }

    @Test
    void menuAnswersWithTheThreeInfoLinesInTheNewMessage() {
        when(competitionFacade.getInfoAboutCompetitions()).thenReturn("c");
        when(participantFacade.getInfoAboutParticipants()).thenReturn("p");
        when(subscribeFacade.getInfoAboutSubscribes(CHAT)).thenReturn("s");
        when(responseContentFactory.getContentForResponse(MENU)).thenReturn(generator);
        when(generator.getContainer("c", "p", "s")).thenReturn(new ResponseContainer("MENU TEXT", null));

        facade.menu(CHAT, "", null);

        var message = (SendMessage) publishedEvent().getMessage();
        assertThat(message.getChatId()).isEqualTo(CHAT);
        assertThat(message.getText()).isEqualTo("MENU TEXT");
    }

    @Test
    void menuFromAButtonEditsTheMessage() {
        when(responseContentFactory.getContentForResponse(MENU)).thenReturn(generator);
        when(generator.getContainer(null, null, null)).thenReturn(new ResponseContainer("MENU TEXT", null));

        facade.menu(CHAT, "", 7);

        var message = (EditMessageText) publishedEvent().getMessage();
        assertThat(message.getMessageId()).isEqualTo(7);
        assertThat(message.getText()).isEqualTo("MENU TEXT");
    }

    @Test
    void startSendsTheGreetingAsANewMessage() {
        when(responseContentFactory.getContentForResponse(START)).thenReturn(generator);
        when(generator.getContainer()).thenReturn(new ResponseContainer("HELLO", null));

        facade.start(CHAT);

        var message = (SendMessage) publishedEvent().getMessage();
        assertThat(message.getText()).isEqualTo("HELLO");
    }
}
