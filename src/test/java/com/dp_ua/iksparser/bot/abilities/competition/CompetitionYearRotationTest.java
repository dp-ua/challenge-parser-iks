package com.dp_ua.iksparser.bot.abilities.competition;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.service.YearRange;

class CompetitionYearRotationTest {

    private static final YearRange RANGE = new YearRange("2021", "2024");
    private static final int CURRENT_YEAR = 2023;

    @Test
    @DisplayName("from any a step in either direction starts from the current year")
    void fromAnyStartsFromTheCurrentYear() {
        assertThat(CompetitionFilterRotation.year(RANGE, 0, 1, CURRENT_YEAR)).isEqualTo(2023);
        assertThat(CompetitionFilterRotation.year(RANGE, 0, -1, CURRENT_YEAR)).isEqualTo(2023);
    }

    @Test
    @DisplayName("after the first and the last year comes any, then the circle starts again from the current year")
    void goesThroughAnyAtBothEnds() {
        assertThat(CompetitionFilterRotation.year(RANGE, 2024, 1, CURRENT_YEAR)).isZero();
        assertThat(CompetitionFilterRotation.year(RANGE, 2021, -1, CURRENT_YEAR)).isZero();
        assertThat(CompetitionFilterRotation.year(RANGE, 2023, 1, CURRENT_YEAR)).isEqualTo(2024);
        assertThat(CompetitionFilterRotation.year(RANGE, 2023, -1, CURRENT_YEAR)).isEqualTo(2022);
    }

    @Test
    @DisplayName("a current year without competitions in the database is moved to the nearest year of the range")
    void currentYearOutsideTheRangeIsMovedIntoIt() {
        assertThat(CompetitionFilterRotation.year(RANGE, 0, 1, 2030)).isEqualTo(2024);
        assertThat(CompetitionFilterRotation.year(RANGE, 0, -1, 2010)).isEqualTo(2021);
    }

    @Test
    void yearOutsideTheRangeStartsFromTheCurrentYear() {
        assertThat(CompetitionFilterRotation.year(RANGE, 1999, 1, CURRENT_YEAR)).isEqualTo(2023);
    }

    @Test
    void currentYearAfterTheRangeIsMovedToTheLastYearEvenInTheMiddleOfTheCircle() {
        assertThat(CompetitionFilterRotation.year(RANGE, 2030, -1, CURRENT_YEAR)).isEqualTo(2023);
    }

    @Test
    void rangeWithoutOneBoundHasOnlyAny() {
        assertThat(CompetitionFilterRotation.year(new YearRange("2021", null), 0, 1, CURRENT_YEAR)).isZero();
        assertThat(CompetitionFilterRotation.year(new YearRange(null, "2021"), 0, 1, CURRENT_YEAR)).isZero();
    }

    @Test
    void withoutCompetitionsTheOnlyValueIsAny() {
        var empty = new YearRange(null, null);

        assertThat(CompetitionFilterRotation.year(empty, 0, 1, CURRENT_YEAR)).isZero();
        assertThat(CompetitionFilterRotation.year(empty, 0, -1, CURRENT_YEAR)).isZero();
    }
}
