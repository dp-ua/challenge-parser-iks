package com.dp_ua.iksparser.dba.service;

import static com.dp_ua.iksparser.configuration.Constants.FORMATTER;
import static org.apache.commons.lang3.StringUtils.SPACE;

import java.text.Collator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import com.dp_ua.iksparser.dba.dto.CompetitionDto;
import com.dp_ua.iksparser.dba.dto.CompetitionFilter;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.CompetitionStatus;
import com.dp_ua.iksparser.dba.entity.DayEntity;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.repo.CompetitionRepo;
import com.dp_ua.iksparser.service.PageableService;
import com.dp_ua.iksparser.service.YearRange;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Component
@Transactional
@RequiredArgsConstructor
public class CompetitionService {

    private final CompetitionRepo repo;
    private final PageableService pageableService;
    private final DayService dayService;

    public List<CompetitionEntity> findAllOrderByUpdated() {
        return repo.findAllByOrderByUpdated();
    }

    public List<CompetitionEntity> findAllOrderByBeginDateDesc() {
        var all = repo.findAll();
        all.sort((o1, o2) -> dateComparator.compare(o1.getBeginDate(), o2.getBeginDate()));
        Collections.reverse(all);
        return all;
    }

    public List<CompetitionEntity> getFilledCompetitions() {
        return repo.findAllWithFilledDays();
    }

    /**
     * @return competitions that have at least one event with neither a start list nor a result link
     */
    public List<CompetitionEntity> findCompetitionsWithNotFilledEvents() {
        return repo.findAllWithNotFilledEvents();
    }

    /**
     * @return ids of competitions that already have loaded days
     */
    public Set<Long> findFilledCompetitionIds() {
        return new HashSet<>(repo.findAllFilledIds());
    }

    public YearRange getMinAndMaxYear() {
        var beginDates = repo.findAllBeginDates();

        var years = beginDates.stream()
                .map(date -> {
                    try {
                        return LocalDate.parse(date, FORMATTER).getYear();
                    } catch (Exception e) {
                        throw new IllegalArgumentException("Invalid date format: " + date, e);
                    }
                })
                .sorted()
                .toList();

        if (!years.isEmpty()) {
            return new YearRange(years.get(0).toString(), years.get(years.size() - 1).toString());
        }
        return new YearRange(null, null);
    }

    private final Comparator<String> dateComparator = (o1, o2) -> {
        var date1 = getParsedDate(o1);
        var date2 = getParsedDate(o2);
        return date1.compareTo(date2);
    };

    public LocalDate getParsedDate(String textDate) {
        return LocalDate.parse(textDate, FORMATTER);
    }

    /**
     * Saves or updates a competition entity.
     * If the URL has changed, clears all days and their related data as they need to be re-parsed.
     *
     * @param competition The competition entity to save or update
     * @return The saved or updated competition entity
     */
    public CompetitionEntity saveOrUpdate(CompetitionEntity competition) {
        var competitionFromDb = getCompetitionFromDb(competition);
        return competitionFromDb
                .map(competitionEntity -> {
                    var oldUrl = competitionEntity.getUrl();
                    var newUrl = competition.getUrl();

                    var urlChanged = !Objects.equals(oldUrl, newUrl);

                    if (urlChanged) {
                        clearCompetitionDays(competitionEntity);
                    }

                    competitionEntity.fillCompetition(competition);
                    return repo.save(competitionEntity);
                })
                .orElseGet(() -> repo.save(competition));
    }

    private Optional<CompetitionEntity> getCompetitionFromDb(CompetitionEntity competition) {
        var competitions = repo.findByNameAndBeginDateAndEndDate(
                competition.getName(),
                competition.getBeginDate(),
                competition.getEndDate()
        );
        if (competitions.size() == 1) {
            return Optional.of(competitions.get(0));
        }
        return competitions.stream()
                .filter(c -> !c.isURLEmpty() || c.isFilled())
                .findFirst();
    }

    public CompetitionEntity findById(long id) {
        return repo.findById(id).orElse(null);
    }

    public CompetitionEntity save(CompetitionEntity competition) {
        return repo.save(competition);
    }

    public CompetitionEntity findByName(String name) {
        return repo.findByName(name);
    }

    public void flush() {
        repo.flush();
    }

    public long count() {
        return repo.count();
    }

    @Transactional
    public Page<CompetitionDto> getCompetitions(String text, String status, int page, int size) {
        var content = findAllOrderByBeginDateDesc();
        if (StringUtils.isNotEmpty(status)) {
            content = getCompetitionFilteredByStatus(status, content);
        }
        if (Objects.nonNull(text)) {
            content = getCompetitionsFilteredByText(text, content);
        }
        return getCompetitionDtos(content, page, size);
    }

    private List<CompetitionEntity> getCompetitionFilteredByStatus(String status, List<CompetitionEntity> content) {
        var filter = getParts(status.toLowerCase());

        content = content.stream().filter(
                        competition ->
                                filter.stream().anyMatch(
                                        part ->
                                                StringUtils.containsIgnoreCase(competition.getStatus(), part)
                                )
                )
                .toList();
        return content;
    }

    private List<CompetitionEntity> getCompetitionsFilteredByText(String text, List<CompetitionEntity> content) {
        var parts = getParts(text.toLowerCase());
        content = content.stream().filter(
                        competition ->
                                parts.stream().allMatch(
                                        part ->
                                                competition.getName().toLowerCase().contains(part)
                                )
                )
                .toList();
        return content;
    }

    private List<String> getParts(String text) {
        return Arrays.asList(text.split(SPACE));
    }

    private Page<CompetitionDto> getCompetitionDtos(List<CompetitionEntity> content, int page, int size) {
        var result = pageableService.getPage(content, page, size);
        return result.map(this::toDTO);
    }

    /**
     * Clears all days associated with a competition.
     * This will cascade delete all events, heats, and heat lines associated with these days.
     *
     * @param competition The competition entity whose days should be cleared
     */
    private void clearCompetitionDays(CompetitionEntity competition) {
        if (!CollectionUtils.isEmpty(competition.getDays())) {
            var daysToRemove = new ArrayList<>(competition.getDays());

            for (DayEntity day : daysToRemove) {
                day.setCompetition(null);
            }

            competition.getDays().clear();
        }
    }

    public CompetitionDto toDTO(CompetitionEntity competition) {
        var dto = new CompetitionDto();
        dto.setId(competition.getId());
        dto.setDays(competition.getDays()
                .stream()
                .map(dayService::toDTO)
                .toList()
        );
        dto.setName(competition.getName());
        dto.setStatus(competition.getStatus());
        dto.setBeginDate(competition.getBeginDate());
        dto.setEndDate(competition.getEndDate());
        dto.setCountry(competition.getCountry());
        dto.setCity(competition.getCity());
        dto.setUrl(competition.getUrl());
        return dto;
    }

    public Page<CompetitionEntity> getPagedCompetitionsClosetToDate(LocalDateTime date, int pageSize, CompetitionFilter filter) {
        var content = findFiltered(filter);
        int page = getPage(date, pageSize, content);
        return pageableService.getPage(content, page, pageSize);
    }

    public Page<CompetitionEntity> getPagedCompetitions(int page, int pageSize, CompetitionFilter filter) {
        var content = findFiltered(filter);
        return pageableService.getPage(content, page, pageSize);
    }

    /**
     * @return competitions matching the filter, newest first
     */
    public List<CompetitionEntity> findFiltered(CompetitionFilter filter) {
        var content = findAllOrderByBeginDateDesc();
        if (StringUtils.isNotEmpty(filter.city())) {
            content = content.stream().filter(c -> filter.city().equals(c.getCity())).toList();
        }
        if (filter.month() > 0) {
            content = content.stream()
                    .filter(c -> getParsedDate(c.getBeginDate()).getMonthValue() == filter.month())
                    .toList();
        }
        if (filter.filled() != CompetitionFilter.FilledMode.ALL) {
            var filledIds = findFilledCompetitionIds();
            var wantFilled = filter.filled() == CompetitionFilter.FilledMode.FILLED;
            content = content.stream().filter(c -> filledIds.contains(c.getId()) == wantFilled).toList();
        }
        return content;
    }

    /**
     * @return cities that have at least one competition, in alphabetical order of the Ukrainian alphabet
     */
    public List<String> getCities() {
        var collator = Collator.getInstance(Locale.forLanguageTag("uk"));
        return repo.findAllCities().stream().sorted(collator).toList();
    }

    private int getPage(LocalDateTime date, int pageSize, List<CompetitionEntity> content) {
        int page;
        if (content.isEmpty()) {
            return 0;
        }

        Map<Long, Integer> compareMap = new HashMap<>();
        for (int i = 0; i < content.size(); i++) {
            var competition = content.get(i);
            var competitionDate = LocalDateTime.parse(
                    String.format("%s %s",
                            competition.getBeginDate(), date.format(DateTimeFormatter.ofPattern("HH:mm:ss"))),
                    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"));
            long hours = Math.abs(ChronoUnit.HOURS.between(date, competitionDate));
            compareMap.put(hours, i);
        }
        int index = compareMap.get(Collections.min(compareMap.keySet()));
        page = index / pageSize;
        return page;
    }

    public List<String> getAllStatuses() {
        return Arrays.stream(CompetitionStatus.values()).map(CompetitionStatus::getName).toList();
    }

    public void delete(CompetitionEntity c) {
        repo.delete(c);
    }

    public Page<CompetitionEntity> findCompetitionsByParticipant(ParticipantEntity participant, int page, int limit) {
        return repo.findCompetitionsByParticipant(participant.getId(), pageableService.createPageRequest(page, limit));
    }

    public Optional<CompetitionEntity> getCompetitionByHeatLine(HeatLineEntity heatLineEntity) {
        return repo.findCompetitionByHeatLine(heatLineEntity.getId());
    }

}