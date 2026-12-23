package com.dp_ua.iksparser.bot.abilities.competition;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.dba.dto.CompetitionFilter.FilledMode;

class CompetitionFilterRotationTest {

    private static final List<String> CITIES = List.of("Київ", "Львів", "Одеса");

    @Test
    @DisplayName("city forward: any -> first -> ... -> last -> any")
    void cityForwardGoesInACircle() {
        assertThat(CompetitionFilterRotation.city(CITIES, null, 1)).isEqualTo("Київ");
        assertThat(CompetitionFilterRotation.city(CITIES, "Київ", 1)).isEqualTo("Львів");
        assertThat(CompetitionFilterRotation.city(CITIES, "Одеса", 1)).isNull();
    }

    @Test
    @DisplayName("city backward: any -> last -> ... -> first -> any")
    void cityBackwardGoesInACircle() {
        assertThat(CompetitionFilterRotation.city(CITIES, null, -1)).isEqualTo("Одеса");
        assertThat(CompetitionFilterRotation.city(CITIES, "Львів", -1)).isEqualTo("Київ");
        assertThat(CompetitionFilterRotation.city(CITIES, "Київ", -1)).isNull();
    }

    @Test
    void cityThatDisappearedStartsFromAny() {
        assertThat(CompetitionFilterRotation.city(CITIES, "Харків", 1)).isEqualTo("Київ");
    }

    @Test
    void withoutCitiesTheOnlyValueIsAny() {
        assertThat(CompetitionFilterRotation.city(List.of(), null, 1)).isNull();
        assertThat(CompetitionFilterRotation.city(List.of(), null, -1)).isNull();
    }

    @Test
    void monthGoesThroughJanuaryAndDecemberBackToAny() {
        assertThat(CompetitionFilterRotation.month(0, 1)).isEqualTo(1);
        assertThat(CompetitionFilterRotation.month(12, 1)).isZero();
        assertThat(CompetitionFilterRotation.month(0, -1)).isEqualTo(12);
        assertThat(CompetitionFilterRotation.month(1, -1)).isZero();
    }

    @Test
    void filledGoesAllFilledNotFilledAll() {
        assertThat(CompetitionFilterRotation.filled(FilledMode.ALL)).isEqualTo(FilledMode.FILLED);
        assertThat(CompetitionFilterRotation.filled(FilledMode.FILLED)).isEqualTo(FilledMode.NOT_FILLED);
        assertThat(CompetitionFilterRotation.filled(FilledMode.NOT_FILLED)).isEqualTo(FilledMode.ALL);
    }
}
