package com.dp_ua.iksparser.bot.abilities.subscribe;

import com.dp_ua.iksparser.bot.abilities.infoview.SubscriptionView;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContainer;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentFactory;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentGenerator;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.configuration.ViewProperties;
import com.dp_ua.iksparser.dba.entity.SubscriberEntity;
import com.dp_ua.iksparser.dba.service.SubscriberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

import java.util.List;

import static com.dp_ua.iksparser.service.MessageCreator.SERVICE;
import static com.dp_ua.iksparser.bot.abilities.response.ResponseType.SUBSCRIPTIONS_LIST;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscribeFacadeImplTest {

    private static final String CHAT_ID = "100";
    private static final int PAGE_SIZE = 4;

    @Mock
    private SubscriberService subscriberService;
    @Mock
    private ApplicationEventPublisher publisher;
    @Mock
    private ResponseContentFactory responseContentFactory;
    @Mock
    private SubscriptionView view;

    private SubscribeFacadeImpl facade;

    @BeforeEach
    void setUp() {
        var viewProperties = new ViewProperties();
        viewProperties.getParticipants().setPageSize(PAGE_SIZE);
        facade = new SubscribeFacadeImpl(viewProperties, subscriberService, publisher, responseContentFactory, view);
    }

    private SendMessageEvent publishedEvent() {
        var captor = ArgumentCaptor.forClass(SendMessageEvent.class);
        verify(publisher).publishEvent(captor.capture());
        return captor.getValue();
    }

    @Test
    void subscribeAndIsSubscribedGoToTheService() {
        var participant = participant();
        when(subscriberService.isSubscribed(CHAT_ID, participant)).thenReturn(true);

        facade.subscribe(CHAT_ID, participant);

        verify(subscriberService).subscribe(CHAT_ID, participant);
        assertThat(facade.isSubscribed(CHAT_ID, participant)).isTrue();
    }

    @Test
    void unsubscribeOfOneParticipantGoesToTheService() {
        var participant = participant();

        facade.unsubscribe(CHAT_ID, participant);

        verify(subscriberService).unsubscribe(CHAT_ID, participant);
    }

    @Test
    void unsubscribeOfChatRemovesEverySubscriptionOfTheChat() {
        var first = participant("Ivan", "First");
        var second = participant("Petro", "Second");
        when(subscriberService.findAllByChatId(CHAT_ID)).thenReturn(List.of(
                new SubscriberEntity(CHAT_ID, first), new SubscriberEntity(CHAT_ID, second)));

        facade.unsubscribe(CHAT_ID);

        verify(subscriberService).unsubscribe(CHAT_ID, first);
        verify(subscriberService).unsubscribe(CHAT_ID, second);
    }

    @Test
    void unsubscribeOfChatWithoutSubscriptionsDoesNothing() {
        when(subscriberService.findAllByChatId(CHAT_ID)).thenReturn(List.of());

        facade.unsubscribe(CHAT_ID);

        verify(subscriberService, never()).unsubscribe(any(), any());
    }

    @Test
    void infoAboutSubscribesUsesTheCountOfTheChat() {
        when(subscriberService.subscribersCount(CHAT_ID)).thenReturn(3);
        when(view.subscriptionsDetails(3)).thenReturn("[details]");

        assertThat(facade.getInfoAboutSubscribes(CHAT_ID)).isEqualTo("[details]");
    }

    @Test
    void showSubscriptionsSendsANewMessageWithTextAndKeyboard() {
        var subscriptions = List.of(new SubscriberEntity(CHAT_ID, participant()));
        var keyboard = SERVICE.getKeyboard(List.of());
        when(subscriberService.findAllByChatId(CHAT_ID)).thenReturn(subscriptions);
        when(view.subscriptions(subscriptions)).thenReturn("subscriptions text");
        when(view.getSubscriptionsKeyboard()).thenReturn(keyboard);

        facade.showSubscriptions(CHAT_ID, 0, null);

        var event = publishedEvent();
        assertThat(event.getMsgType()).isEqualTo(SendMessageEvent.MsgType.SEND_MESSAGE);
        var message = (SendMessage) event.getMessage();
        assertThat(message.getChatId()).isEqualTo(CHAT_ID);
        assertThat(message.getText()).isEqualTo("subscriptions text");
        assertThat(message.getReplyMarkup()).isSameAs(keyboard);
    }

    @Test
    void showSubscriptionsEditsTheMessageWhenItsIdIsGiven() {
        when(subscriberService.findAllByChatId(CHAT_ID)).thenReturn(List.of());
        when(view.subscriptions(List.of())).thenReturn("subscriptions text");
        when(view.getSubscriptionsKeyboard()).thenReturn(SERVICE.getKeyboard(List.of()));

        facade.showSubscriptions(CHAT_ID, 0, 55);

        var event = publishedEvent();
        assertThat(event.getMsgType()).isEqualTo(SendMessageEvent.MsgType.EDIT_MESSAGE);
        assertThat(((EditMessageText) event.getMessage()).getMessageId()).isEqualTo(55);
    }

    @Test
    void showSubscriptionsListAsksTheServiceForThePageOfConfiguredSizeAndRendersIt() {
        var page = new PageImpl<>(List.of(participant()));
        var generator = mock(ResponseContentGenerator.class);
        var keyboard = SERVICE.getKeyboard(List.of());
        when(subscriberService.getSubscriptions(CHAT_ID, 2, PAGE_SIZE)).thenReturn(page);
        when(responseContentFactory.getContentForResponse(SUBSCRIPTIONS_LIST)).thenReturn(generator);
        when(generator.getContainer(page)).thenReturn(new ResponseContainer("list text", keyboard));

        facade.showSubscriptionsList(CHAT_ID, 2, 77);

        var event = publishedEvent();
        assertThat(event.getMsgType()).isEqualTo(SendMessageEvent.MsgType.EDIT_MESSAGE);
        var message = (EditMessageText) event.getMessage();
        assertThat(message.getText()).isEqualTo("list text");
        assertThat(message.getMessageId()).isEqualTo(77);
        assertThat(message.getReplyMarkup()).isSameAs(keyboard);
    }
}
