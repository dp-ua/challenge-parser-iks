package com.dp_ua.iksparser.dba.repo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import com.dp_ua.iksparser.dba.entity.StatisticEntity;

@DataJpaTest
class StatisticRepoTest {

    private static final String CHAT = "100";
    private static final String OTHER_CHAT = "200";

    @Autowired
    private StatisticRepo repo;

    @Test
    void countByChatId_countsOnlyThatChat() {
        repo.save(new StatisticEntity(CHAT, "Ivan", "/start"));
        repo.save(new StatisticEntity(CHAT, "Ivan", "/help"));
        repo.save(new StatisticEntity(OTHER_CHAT, "Petro", "/start"));

        assertThat(repo.countByChatId(CHAT)).isEqualTo(2);
        assertThat(repo.countByChatId("unknown")).isZero();
    }

    @Test
    void findByUpdatedInDate_findsRecordsOfToday_notOfOtherDays() {
        var saved = repo.save(new StatisticEntity(CHAT, "Ivan", "/start"));

        assertThat(repo.findByUpdatedInDate(LocalDate.now())).containsExactly(saved);
        assertThat(repo.findByUpdatedInDate(LocalDate.now().minusDays(1))).isEmpty();
    }
}
