package com.dp_ua.iksparser.dba.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competitionWithUrl;

class CompetitionEntityCanBeUpdatedTest {

    @Test
    void normalUrl_canBeUpdated() {
        assertTrue(competitionWithUrl("https://example.com/competition/1").isCanBeUpdated());
    }

    @Test
    void emptyUrl_cannotBeUpdated() {
        assertFalse(competitionWithUrl("").isCanBeUpdated());
        assertFalse(competitionWithUrl(null).isCanBeUpdated());
    }

    @Test
    void pdfUrl_cannotBeUpdated() {
        assertFalse(competitionWithUrl("https://example.com/file.pdf").isCanBeUpdated());
    }
}
