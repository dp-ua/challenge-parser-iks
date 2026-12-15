package com.dp_ua.iksparser.dba.repo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

@DataJpaTest
class ParticipantRepoTest {

    @Autowired
    ParticipantRepo participantRepo;

    @BeforeEach
    void setUp() {
        participantRepo.deleteAll();
        participantRepo.save(participant("Kolya", "Targetov"));
        participantRepo.save(participant("Vasya", "Kotargetanov"));
        // add 2 duplicates
        participantRepo.save(participant("Ulya", "Boolya", "2000-01-01"));
        participantRepo.save(participant("Ulya", "Boolya", "2000-01-01"));
    }

    @Test
    void shouldFindAll() {
        List<ParticipantEntity> found = participantRepo.findAll();
        assertEquals(4, found.size());
    }

    @Test
    void shouldFindDuplicates() {
        List<ParticipantEntity> duplicates = participantRepo.findDuplicates();
        assertEquals(2, duplicates.size());
    }

}