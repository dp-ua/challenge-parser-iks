package com.dp_ua.iksparser.bot.abilities.competition;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.dba.dto.CompetitionFilter;
import com.dp_ua.iksparser.dba.dto.CompetitionFilter.FilledMode;

class CompetitionListStateHolderTest {

    private static final String CHAT = "1";
    private static final Instant NOW = Instant.parse("2026-12-23T10:00:00Z");
    private static final CompetitionListState STATE =
            new CompetitionListState(new CompetitionFilter("Київ", 5, 0, FilledMode.FILLED), 2);

    private final CompetitionListStateHolder holder = new CompetitionListStateHolder();

    @Test
    void savedStateIsFoundAndLaterSaveReplacesIt() {
        holder.save(CHAT, STATE, NOW);
        holder.save(CHAT, CompetitionListState.INITIAL, NOW.plusSeconds(1));

        assertThat(holder.find(CHAT, NOW.plusSeconds(2))).contains(CompetitionListState.INITIAL);
    }

    @Test
    void stateIsForgottenAfterAnHourWithoutUse() {
        holder.save(CHAT, STATE, NOW);

        assertThat(holder.find(CHAT, NOW.plus(Duration.ofMinutes(59)))).contains(STATE);
        assertThat(holder.find(CHAT, NOW.plus(Duration.ofMinutes(61)))).isEmpty();
    }

    @Test
    void expiredStateOfOtherChatsIsRemovedOnSave() {
        holder.save("old chat", STATE, NOW);

        holder.save(CHAT, STATE, NOW.plus(Duration.ofHours(2)));

        assertThat(holder.find("old chat", NOW.plus(Duration.ofHours(2)))).isEmpty();
    }
}
