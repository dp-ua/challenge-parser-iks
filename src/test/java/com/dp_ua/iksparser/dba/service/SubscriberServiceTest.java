package com.dp_ua.iksparser.dba.service;

import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.entity.SubscriberEntity;
import com.dp_ua.iksparser.dba.repo.SubscriberRepo;
import com.dp_ua.iksparser.service.PageableService;

class SubscriberServiceTest {

    private static final String CHAT_ID = "chat-1";

    private SubscriberRepo repo;
    private SubscriberService service;

    @BeforeEach
    void setUp() {
        repo = mock(SubscriberRepo.class);
        service = new SubscriberService(repo, new PageableService());
    }

    private static SubscriberEntity subscription(String chatId, ParticipantEntity participant) {
        var subscriber = new SubscriberEntity();
        subscriber.setChatId(chatId);
        subscriber.setParticipant(participant);
        return subscriber;
    }

    @Test
    @DisplayName("subscribers of several participants come grouped by participant, from one request")
    void findAllByParticipants_groupsSubscribersByParticipant() {
        var ivan = participant("Ivan", "Petrenko");
        var petro = participant("Petro", "Ivanenko");
        var first = subscription(CHAT_ID, ivan);
        var second = subscription("chat-2", ivan);
        var third = subscription(CHAT_ID, petro);
        when(repo.findByParticipantIn(List.of(ivan, petro))).thenReturn(List.of(first, second, third));

        var grouped = service.findAllByParticipants(List.of(ivan, petro));

        assertThat(grouped).containsOnly(entry(ivan, List.of(first, second)), entry(petro, List.of(third)));
    }

    @Test
    void findAllByParticipants_withoutParticipants_doesNotAskDatabase() {
        assertThat(service.findAllByParticipants(List.of())).isEmpty();

        verify(repo, never()).findByParticipantIn(any());
    }

    @Test
    void subscribe_newSubscription_isSaved() {
        var ivan = participant(1L);
        when(repo.findByChatIdAndParticipant(CHAT_ID, ivan)).thenReturn(Optional.empty());

        service.subscribe(CHAT_ID, ivan);

        var captor = ArgumentCaptor.forClass(SubscriberEntity.class);
        verify(repo).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(subscription(CHAT_ID, ivan));
    }

    @Test
    void subscribe_alreadySubscribed_isNotSavedAgain() {
        var ivan = participant(1L);
        when(repo.findByChatIdAndParticipant(CHAT_ID, ivan)).thenReturn(Optional.of(subscription(CHAT_ID, ivan)));

        service.subscribe(CHAT_ID, ivan);

        verify(repo, never()).save(any());
    }

    @Test
    void unsubscribe_existingSubscription_isDeleted() {
        var ivan = participant(1L);
        var existing = subscription(CHAT_ID, ivan);
        when(repo.findByChatIdAndParticipant(CHAT_ID, ivan)).thenReturn(Optional.of(existing));

        service.unsubscribe(CHAT_ID, ivan);

        verify(repo).delete(existing);
    }

    @Test
    void unsubscribe_withoutSubscription_deletesNothing() {
        var ivan = participant(1L);
        when(repo.findByChatIdAndParticipant(CHAT_ID, ivan)).thenReturn(Optional.empty());

        service.unsubscribe(CHAT_ID, ivan);

        verify(repo, never()).delete(any());
    }

    @Test
    @DisplayName("subscriptions are listed in Ukrainian alphabetical order by surname, then name, and paged")
    void getSubscriptions_isSortedWithUkrainianCollationAndPaged() {
        var yakovenko = participant("Олег", "Яковенко");
        var ivanenko = participant("Олег", "Іваненко");
        var bilyi = participant("Олег", "Білий");
        var anotherBilyi = participant("Андрій", "Білий");
        when(repo.findParticipantsByChatId(CHAT_ID)).thenReturn(List.of(yakovenko, ivanenko, bilyi, anotherBilyi));

        var firstPage = service.getSubscriptions(CHAT_ID, 0, 3);
        var secondPage = service.getSubscriptions(CHAT_ID, 1, 3);

        assertThat(firstPage.getContent()).containsExactly(anotherBilyi, bilyi, ivanenko);
        assertThat(secondPage.getContent()).containsExactly(yakovenko);
        assertThat(firstPage.getTotalElements()).isEqualTo(4);
    }
}
