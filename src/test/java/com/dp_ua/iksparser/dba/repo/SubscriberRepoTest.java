package com.dp_ua.iksparser.dba.repo;

import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.entity.SubscriberEntity;

@DataJpaTest
class SubscriberRepoTest {

    @Autowired
    private SubscriberRepo repo;
    @Autowired
    private TestEntityManager em;

    private SubscriberEntity subscribe(String chatId, ParticipantEntity participant) {
        var subscriber = new SubscriberEntity();
        subscriber.setChatId(chatId);
        subscriber.setParticipant(participant);
        return em.persist(subscriber);
    }

    @Test
    void findByParticipantIn_returnsSubscribersOfGivenParticipantsOnly() {
        var ivan = em.persist(participant("Ivan", "Petrenko"));
        var petro = em.persist(participant("Petro", "Ivanenko"));
        var olena = em.persist(participant("Olena", "Shevchenko"));
        var ofIvan = subscribe("1", ivan);
        var ofPetro = subscribe("2", petro);
        subscribe("3", olena);

        assertThat(repo.findByParticipantIn(List.of(ivan, petro))).containsExactlyInAnyOrder(ofIvan, ofPetro);
    }
}
