package com.dp_ua.iksparser.dba.service;

import java.text.Collator;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.dp_ua.iksparser.dba.dto.CityStatistics;
import com.dp_ua.iksparser.dba.repo.CompetitionRepo;

import lombok.RequiredArgsConstructor;

/**
 * Cities of the competitions menu: the more filled competitions a city has, the earlier it comes; then the more
 * competitions it has in total; then the alphabetical order. The list is built by one grouped query and remembered for a
 * short time, so a new city appears without a restart and the menu does not hit the database on every button.
 */
@Component
@RequiredArgsConstructor
public class CompetitionCityRanking {

    private static final Duration LIFETIME = Duration.ofMinutes(10);

    private final CompetitionRepo repo;

    private volatile Cached cached;

    public List<String> getCities(Instant now) {
        var current = cached;
        if (Objects.nonNull(current) && current.loadedAt().plus(LIFETIME).isAfter(now)) {
            return current.cities();
        }
        var cities = load();
        cached = new Cached(cities, now);
        return cities;
    }

    private List<String> load() {
        var collator = Collator.getInstance(Locale.forLanguageTag("uk"));
        return repo.findCityStatistics().stream()
                .sorted(Comparator.comparingLong(CityStatistics::filled).reversed()
                        .thenComparing(Comparator.comparingLong(CityStatistics::total).reversed())
                        .thenComparing(CityStatistics::city, collator))
                .map(CityStatistics::city)
                .toList();
    }

    private record Cached(List<String> cities, Instant loadedAt) {
    }
}
