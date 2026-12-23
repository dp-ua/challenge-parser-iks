package com.dp_ua.iksparser.service;

import static com.dp_ua.iksparser.dba.entity.CompetitionStatus.C_IN_PROGRESS;
import static com.dp_ua.iksparser.dba.entity.CompetitionStatus.C_NOT_STARTED;
import static com.dp_ua.iksparser.dba.entity.CompetitionStatus.C_PLANED;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.jsoup.nodes.Document;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.dp_ua.iksparser.bot.event.SubscribeEvent;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.DayEntity;
import com.dp_ua.iksparser.dba.entity.EventEntity;
import com.dp_ua.iksparser.dba.entity.HeatEntity;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.service.CompetitionService;
import com.dp_ua.iksparser.dba.service.DayService;
import com.dp_ua.iksparser.dba.service.EventService;
import com.dp_ua.iksparser.dba.service.HeatService;
import com.dp_ua.iksparser.exception.PageNotAvailableException;
import com.dp_ua.iksparser.exception.ParsingException;
import com.dp_ua.iksparser.service.parser.CompetitionPageParser;
import com.dp_ua.iksparser.service.parser.EventPageParser;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Slf4j
@Component
@RequiredArgsConstructor
public class DataUpdateService {

    private final CompetitionService competitionService;
    private final Downloader downloader;
    private final CompetitionPageParser competitionParser;
    private final EventPageParser eventParser;
    private final ApplicationEventPublisher publisher;
    private final DayService dayService;
    private final EventService eventService;
    private final HeatService heatService;
    private final UpdateBackoff backoff;
    private final CompetitionUpdatePolicy updatePolicy;


    /**
     * Updates one competition from the site. Called one by one from {@link CompetitionUpdateQueue}.
     */
    @Transactional
    public void update(long competitionId) {
        var competition = competitionService.findById(competitionId);
        if (Objects.isNull(competition)) {
            log.error("Competition with id {} not found", competitionId);
            return;
        }
        try {
            updateCompetition(competition);
            if (competition.isFilled()) {
                registerUpdateSuccess(competition);
            } else {
                log.info("[{}] Competition page has no days, counted as a failed update day, url: {}",
                        competitionId, competition.getUrl());
                registerUpdateFailure(competitionId, !isAwaitingSchedule(competition));
            }
        } catch (PageNotAvailableException e) {
            log.warn("[{}] Competition page is not available: HTTP {}, url: {} (consecutive failures: {})",
                    competitionId, e.getStatusCode(), e.getUrl(), backoff.failures(competitionId) + 1);
            registerUpdateFailure(competitionId);
        } catch (ParsingException e) {
            log.warn("[{}] Error parsing competition, reason: {}, url: {}",
                    competitionId, e.getMessage(), competition.getUrl());
            // an empty page before the start is normal, so it must not delay the poll when the schedule appears
            registerUpdateFailure(competitionId, !isAwaitingSchedule(competition));
        } catch (Exception e) {
            var root = ExceptionUtils.getRootCause(e);
            log.error("[{}] Error updating competition: {}: {}; root cause: {}", competitionId,
                    e.getClass().getSimpleName(), e.getMessage(), Objects.isNull(root) ? "-" : root.toString(), e);
            registerUpdateFailure(competitionId);
        } finally {
            log.debug("[{}]Finished updating competition", competitionId);
        }
    }

    private void registerUpdateSuccess(CompetitionEntity competition) {
        backoff.registerSuccess(competition.getId());
        if (competition.getFailedUpdateDays() > 0) {
            competition.resetUpdateFailures();
            competitionService.save(competition);
        }
    }

    private boolean isAwaitingSchedule(CompetitionEntity competition) {
        return updatePolicy.isAwaitingSchedule(competition, LocalDate.now());
    }

    private void registerUpdateFailure(long competitionId) {
        registerUpdateFailure(competitionId, true);
    }

    private void registerUpdateFailure(long competitionId, boolean withBackoff) {
        if (withBackoff) {
            backoff.registerFailure(competitionId);
        }
        try {
            var competition = competitionService.findById(competitionId);
            if (Objects.nonNull(competition)) {
                competition.registerUpdateFailure(LocalDate.now());
                competitionService.save(competition);
            }
        } catch (Exception e) {
            log.warn("[{}] Can't register update failure: {}", competitionId, e.getMessage());
        }
    }

    private void updateCompetition(CompetitionEntity competition) throws ParsingException {
        log.debug("[{}] Updating competition", competition.getId());
        var document = downloader.getDocument(competition.getUrl());

        operateDaysAndAddItToCompetition(competition, document);
        var newEvents = operateAndGetNewEventsForDays(competition, document);
        var participations = operateEventsToParseHeats(newEvents);
        competitionService.save(competition);
        if (participations.isEmpty()) {
            log.debug("[{}]No new participants", competition.getId());
        } else if (isNeedToInformSubscribers(competition)) {
            log.info("[{}] Informing subscribers about new participants: [{}]",
                    competition.getId(), participations.size());
            publisher.publishEvent(new SubscribeEvent(this, participations));
        } else {
            log.debug("[{}] No need to inform subscribers. Status: [{}], end date: [{}]",
                    competition.getId(), competition.getStatus(), competition.getEndDate());
        }
    }

    private boolean isNeedToInformSubscribers(CompetitionEntity competition) {
        var date = competitionService.getParsedDate(competition.getEndDate());
        var status = competition.getStatus();
        return isDateForUpdate(date) || isStatusForUpdate(status);
    }

    private boolean isStatusForUpdate(String status) {
        return C_IN_PROGRESS.getName().equals(status) ||
                C_NOT_STARTED.getName().equals(status) ||
                C_PLANED.getName().equals(status);
    }

    private boolean isDateForUpdate(LocalDate date) {
        // if date is more than 2 days ago - no need to inform
        var now = LocalDate.now();
        return date.isEqual(now) ||                                    // today
                date.isEqual(now.minusDays(1)) || // yesterday
                date.isEqual(now.minusDays(2)); // day before yesterday
    }

    private Map<ParticipantEntity, List<HeatLineEntity>> operateEventsToParseHeats(List<EventEntity> events) throws ParsingException {
        Map<ParticipantEntity, List<HeatLineEntity>> participations = new HashMap<>();
        for (EventEntity event : events) {
            if (!event.hasStartListUrl()) {
                log.debug("Event {} has no start list url", event.getEventName());
            } else {
                var eventDocument = downloader.getDocument(event.getStartListUrl());
                var heats = eventParser.getHeats(eventDocument);
                heats.forEach(heat -> {
                    heatService.save(heat);
                    heat.setEvent(event);
                    event.addHeat(heat);
                    extractParticipants(heat, participations);
                });
            }
        }
        return participations;
    }

    private void extractParticipants(HeatEntity heat, Map<ParticipantEntity, List<HeatLineEntity>> participations) {
        heat.getHeatLines().forEach(heatLine -> {
            var participant = heatLine.getParticipant();
            if (participations.containsKey(participant)) {
                participations.get(participant).add(heatLine);
            } else {
                List<HeatLineEntity> heatLines = new ArrayList<>();
                heatLines.add(heatLine);
                participations.put(participant, heatLines);
            }
        });
    }

    private List<EventEntity> operateAndGetNewEventsForDays(CompetitionEntity competition, Document document) {
        List<EventEntity> newEventResults = new ArrayList<>();

        competition.getDays().forEach(day -> {
            var updatedEvents = getUpdatedEvents(competition, document, day);
            var oldEvents = day.getEvents();

            if (oldEvents.isEmpty()) {
                newEventResults.addAll(handleNewEvents(day, updatedEvents));
            } else {
                newEventResults.addAll(processUpdatedEvents(day, updatedEvents, oldEvents));
            }
        });

        return newEventResults;
    }

    private List<EventEntity> getUpdatedEvents(CompetitionEntity competition, Document document, DayEntity day) {
        try {
            return competitionParser.getUnsavedEvents(document, day);
        } catch (Exception e) {
            log.warn("Error parsing events for competition[{}], day[{}]: {}",
                    competition.getId(), day.getDateId(), e.getMessage());
            return new ArrayList<>();
        }
    }

    private List<EventEntity> handleNewEvents(DayEntity day, List<EventEntity> updatedEvents) {
        List<EventEntity> newResults = new ArrayList<>();
        updatedEvents.forEach(event -> {
            if (event.hasStartListUrl()) {
                newResults.add(event);
            }
            saveEventAndSetRelationsToDay(event, day);
        });
        return newResults;
    }

    private List<EventEntity> processUpdatedEvents(DayEntity day, List<EventEntity> updatedEvents, List<EventEntity> oldEvents) {
        return updatedEvents.stream()
                .map(newEvent -> oldEvents.stream()
                        .filter(newEvent::isTheSame)
                        .findFirst()
                        .map(oldEvent -> handleExistingEvent(newEvent, oldEvent))
                        .orElseGet(() -> handleNewEvent(day, newEvent))
                )
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
    }

    private Optional<EventEntity> handleExistingEvent(EventEntity newEvent, EventEntity oldEvent) {
        if (isHasNewInformation(newEvent, oldEvent)) {
            oldEvent.updateEventDetails(newEvent);
            return Optional.of(oldEvent);
        }
        return Optional.empty();
    }

    private Optional<EventEntity> handleNewEvent(DayEntity day, EventEntity newEvent) {
        saveEventAndSetRelationsToDay(newEvent, day);
        if (newEvent.hasStartListUrl() || newEvent.hasResultUrl()) {
            return Optional.of(newEvent);
        }
        return Optional.empty();
    }

    private void saveEventAndSetRelationsToDay(EventEntity event, DayEntity day) {
        eventService.save(event);
        event.setDay(day);
        day.addEvent(event);
    }

    private boolean isHasNewInformation(EventEntity newEvent, EventEntity oldEvent) {
        return newEvent.hasResultUrl() && !oldEvent.hasResultUrl() ||
                newEvent.hasStartListUrl() && !oldEvent.hasStartListUrl();
    }

    private void operateDaysAndAddItToCompetition(CompetitionEntity competition, Document document) throws ParsingException {
        var updatedDays = competitionParser.getUnsavedUnfilledDays(document);
        var oldDays = competition.getDays();
        if (oldDays.isEmpty()) {
            updatedDays.forEach(day -> saveDayAndSetRelationToCompetition(competition, day));
        } else {
            updatedDays.forEach(newDay -> oldDays.stream()
                    .filter(newDay::isTheSame)
                    .findFirst()
                    .ifPresentOrElse(oldDay -> updateDay(competition, oldDay, newDay),
                            () -> saveDayAndSetRelationToCompetition(competition, newDay)
                    ));
        }
    }

    private void updateDay(CompetitionEntity competition, DayEntity oldDay, DayEntity siteDay) {
        if (!oldDay.hasSameLabels(siteDay)) {
            log.info("[{}] Day {} is renamed on the site: {} -> {}", competition.getId(),
                    oldDay.getDateId(), oldDay, siteDay);
            oldDay.updateLabels(siteDay);
        }
        dayService.save(oldDay);
    }

    private void saveDayAndSetRelationToCompetition(CompetitionEntity competition, DayEntity day) {
        dayService.save(day);
        day.setCompetition(competition);
        competition.addDay(day);
    }

}
