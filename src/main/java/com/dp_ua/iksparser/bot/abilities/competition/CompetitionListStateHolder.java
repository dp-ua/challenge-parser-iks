package com.dp_ua.iksparser.bot.abilities.competition;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Keeps the state of the competitions list per chat in memory: a Telegram callback is limited to 64 bytes and cannot
 * carry the filters. A lost state is harmless: the list then starts again with cleared filters.
 */
@Component
public class CompetitionListStateHolder {

    private static final Duration LIFETIME = Duration.ofHours(1);

    private final Map<String, Entry> states = new ConcurrentHashMap<>();

    public Optional<CompetitionListState> find(String chatId, Instant now) {
        evictExpired(now);
        return Optional.ofNullable(states.get(chatId)).map(Entry::state);
    }

    public void save(String chatId, CompetitionListState state, Instant now) {
        evictExpired(now);
        states.put(chatId, new Entry(state, now));
    }

    private void evictExpired(Instant now) {
        var oldest = now.minus(LIFETIME);
        states.values().removeIf(entry -> entry.touched().isBefore(oldest));
    }

    private record Entry(CompetitionListState state, Instant touched) {
    }
}
