package com.dp_ua.iksparser.dba.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;

import com.dp_ua.iksparser.dba.entity.StatisticEntity;
import com.dp_ua.iksparser.dba.repo.StatisticRepo;

class StatisticServiceTest {

    @Test
    void save_storesChatNameAndText() {
        var repo = mock(StatisticRepo.class);
        var captor = ArgumentCaptor.forClass(StatisticEntity.class);

        new StatisticService(repo).save("100", "Ivan", "/start");

        verify(repo).save(captor.capture());
        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(new StatisticEntity("100", "Ivan", "/start"));
    }
}
