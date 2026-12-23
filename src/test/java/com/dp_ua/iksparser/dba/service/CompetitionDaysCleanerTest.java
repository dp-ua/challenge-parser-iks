package com.dp_ua.iksparser.dba.service;

import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.DayTestUtils.day;
import static com.dp_ua.iksparser.testdata.EventTestUtils.eventWithStartList;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heat;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatLine;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.TEST_CHAT_ID_1;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createSentNotification;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestNotification;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.DayEntity;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.NotificationQueueEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

/**
 * The days of a competition leave the database together with their events, heats, heat lines and the queued
 * notifications that point at those lines (the queue has a foreign key to the heat line).
 */
@DataJpaTest
@Import(CompetitionDaysCleaner.class)
class CompetitionDaysCleanerTest {

    @Autowired
    private CompetitionDaysCleaner cleaner;
    @Autowired
    private TestEntityManager em;

    private CompetitionEntity competition;
    private ParticipantEntity ivan;

    @BeforeEach
    void setUp() {
        ivan = em.persist(participant("Ivan", "Petrenko"));
        competition = competition("Cleaned", "01.01.2024");
        var line = addDayWithHeatLine(competition, 1);
        em.persist(competition);
        em.persist(createTestNotification(TEST_CHAT_ID_1, ivan, line));
        em.persist(createSentNotification(TEST_CHAT_ID_1, ivan, line));
        reload();
    }

    /** Empties the session so that the cleaner works on freshly loaded entities, like in a real update. */
    private void reload() {
        em.flush();
        em.clear();
        competition = em.find(CompetitionEntity.class, competition.getId());
    }

    private HeatLineEntity addDayWithHeatLine(CompetitionEntity owner, int number) {
        var day = day(number, owner);
        var event = eventWithStartList();
        event.setDay(day);
        day.addEvent(event);
        var heat = heat();
        heat.setEvent(event);
        event.addHeat(heat);
        var line = heatLine(ivan, 1);
        line.setHeat(heat);
        heat.addHeatLine(line);
        return line;
    }

    private long count(Class<?> type) {
        return em.getEntityManager()
                .createQuery("select count(e) from " + type.getSimpleName() + " e", Long.class)
                .getSingleResult();
    }

    @Test
    @DisplayName("removeAllDays: days, events, heats, lines and every notification of them are deleted, the participant stays")
    void removeAllDays_deletesDaysWithContentAndNotifications() {
        cleaner.removeAllDays(competition);
        em.flush();
        em.clear();

        assertThat(count(DayEntity.class)).isZero();
        assertThat(count(HeatLineEntity.class)).isZero();
        assertThat(count(NotificationQueueEntity.class)).isZero();
        assertThat(count(ParticipantEntity.class)).isEqualTo(1);
        assertThat(count(CompetitionEntity.class)).isEqualTo(1);
    }

    @Test
    @DisplayName("removeAllDays: only the days of that competition go away, the other day and its notifications stay")
    void removeAllDays_keepsOtherCompetitions() {
        var other = competition("Other", "01.02.2024");
        var otherLine = addDayWithHeatLine(other, 2);
        em.persist(other);
        em.persist(createTestNotification(TEST_CHAT_ID_1, ivan, otherLine));
        reload();

        cleaner.removeAllDays(competition);
        em.flush();
        em.clear();

        assertThat(count(DayEntity.class)).isEqualTo(1);
        assertThat(count(NotificationQueueEntity.class)).isEqualTo(1);
    }

    @Test
    @DisplayName("a competition without days: nothing happens")
    void noDays_nothingHappens() {
        var empty = em.persist(competition("Empty", "01.03.2024"));

        cleaner.removeAllDays(empty);
        em.flush();

        assertThat(count(DayEntity.class)).isEqualTo(1);
    }
}
