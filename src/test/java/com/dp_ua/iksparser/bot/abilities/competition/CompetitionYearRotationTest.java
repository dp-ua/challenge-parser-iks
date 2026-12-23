package com.dp_ua.iksparser.bot.abilities.competition;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.service.YearRange;

class CompetitionYearRotationTest {

    private static final YearRange RANGE = new YearRange("2021", "2023");

    @Test
    @DisplayName("year forward: any -> first year -> ... -> last year -> any")
    void forwardGoesFromAnyThroughAllYearsAndBack() {
        assertThat(CompetitionFilterRotation.year(RANGE, 0, 1)).isEqualTo(2021);
        assertThat(CompetitionFilterRotation.year(RANGE, 2021, 1)).isEqualTo(2022);
        assertThat(CompetitionFilterRotation.year(RANGE, 2023, 1)).isZero();
    }

    @Test
    void backwardFromAnyGoesToTheLastYear() {
        assertThat(CompetitionFilterRotation.year(RANGE, 0, -1)).isEqualTo(2023);
        assertThat(CompetitionFilterRotation.year(RANGE, 2021, -1)).isZero();
    }

    @Test
    void yearOutsideTheRangeStartsFromAny() {
        assertThat(CompetitionFilterRotation.year(RANGE, 1999, 1)).isEqualTo(2021);
    }

    @Test
    void withoutCompetitionsTheOnlyValueIsAny() {
        var empty = new YearRange(null, null);

        assertThat(CompetitionFilterRotation.year(empty, 0, 1)).isZero();
        assertThat(CompetitionFilterRotation.year(empty, 0, -1)).isZero();
    }
}
