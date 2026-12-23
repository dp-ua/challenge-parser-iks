package com.dp_ua.iksparser.service;

import static com.dp_ua.iksparser.dba.entity.CompetitionStatus.C_FINISHED;
import static com.dp_ua.iksparser.dba.entity.CompetitionStatus.C_IN_PROGRESS;
import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.DayTestUtils.day;
import static com.dp_ua.iksparser.testdata.EventTestUtils.event;
import static com.dp_ua.iksparser.testdata.EventTestUtils.eventWithStartList;
import static com.dp_ua.iksparser.testdata.EventTestUtils.eventWithStartListAndResult;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatOf;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.jsoup.nodes.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import com.dp_ua.iksparser.bot.event.SubscribeEvent;
import com.dp_ua.iksparser.configuration.CompetitionProperties;
import com.dp_ua.iksparser.configuration.Constants;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.EventEntity;
import com.dp_ua.iksparser.dba.service.CompetitionService;
import com.dp_ua.iksparser.dba.service.DayService;
import com.dp_ua.iksparser.dba.service.EventService;
import com.dp_ua.iksparser.dba.service.HeatService;
import com.dp_ua.iksparser.exception.PageNotAvailableException;
import com.dp_ua.iksparser.service.parser.CompetitionPageParser;
import com.dp_ua.iksparser.service.parser.EventPageParser;

/** How {@link DataUpdateService} merges the events found on the site into the stored days. */
class DataUpdateServiceEventsTest {

    private static final long COMPETITION_ID = 5L;

    private Downloader downloader;
    private CompetitionPageParser competitionParser;
    private EventPageParser eventParser;
    private ApplicationEventPublisher publisher;
    private EventService eventService;
    private UpdateBackoff backoff;
    private DataUpdateService service;

    private CompetitionEntity competition;

    @BeforeEach
    void setUp() throws Throwable {
        var competitionService = mock(CompetitionService.class);
        when(competitionService.getParsedDate(anyString())).thenCallRealMethod();
        downloader = mock(Downloader.class);
        competitionParser = mock(CompetitionPageParser.class);
        eventParser = mock(EventPageParser.class);
        publisher = mock(ApplicationEventPublisher.class);
        eventService = mock(EventService.class);
        backoff = new UpdateBackoff();
        service = new DataUpdateService(competitionService, downloader, competitionParser, eventParser, publisher,
                mock(DayService.class), eventService, mock(HeatService.class), backoff,
                new CompetitionUpdatePolicy(new CompetitionProperties()));

        competition = competition(COMPETITION_ID);
        competition.setStatus(C_IN_PROGRESS.getName());
        competition.setEndDate(formatted(LocalDate.now()));
        when(competitionService.findById(COMPETITION_ID)).thenReturn(competition);

        when(downloader.getDocument(anyString())).thenReturn(mock(Document.class));
        when(competitionParser.getUnsavedUnfilledDays(any())).thenReturn(List.of(day(1)));
    }

    private static String formatted(LocalDate date) {
        return date.format(Constants.FORMATTER);
    }

    private void siteHasEvents(EventEntity... events) throws Throwable {
        when(competitionParser.getUnsavedEvents(any(), any())).thenReturn(List.of(events));
    }

    @Test
    @DisplayName("new event with a start list: its heats are saved and the subscribers are informed")
    void newEventWithStartList_informsSubscribers() throws Throwable {
        var ivan = participant("Ivan", "Petrenko");
        var heat = heatOf(ivan);
        var newEvent = eventWithStartList();
        siteHasEvents(newEvent);
        when(eventParser.getHeats(any())).thenReturn(List.of(heat));

        service.update(COMPETITION_ID);

        var captor = ArgumentCaptor.forClass(SubscribeEvent.class);
        verify(publisher).publishEvent(captor.capture());
        assertThat(captor.getValue().getParticipations()).isEqualTo(Map.of(ivan, heat.getHeatLines()));
        assertThat(competition.getDays().get(0).getEvents()).containsExactly(newEvent);
        assertThat(newEvent.getHeats()).containsExactly(heat);
        verify(eventService).save(newEvent);
    }

    @Test
    @DisplayName("a finished competition that ended long ago does not inform subscribers")
    void oldFinishedCompetition_doesNotInformSubscribers() throws Throwable {
        competition.setStatus(C_FINISHED.getName());
        competition.setEndDate(formatted(LocalDate.now().minusDays(10)));
        siteHasEvents(eventWithStartList());
        when(eventParser.getHeats(any())).thenReturn(List.of(heatOf(participant())));

        service.update(COMPETITION_ID);

        verify(publisher, never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("a finished competition that ended two days ago still informs subscribers")
    void recentlyFinishedCompetition_informsSubscribers() throws Throwable {
        competition.setStatus(C_FINISHED.getName());
        competition.setEndDate(formatted(LocalDate.now().minusDays(2)));
        siteHasEvents(eventWithStartList());
        when(eventParser.getHeats(any())).thenReturn(List.of(heatOf(participant())));

        service.update(COMPETITION_ID);

        verify(publisher).publishEvent(any(SubscribeEvent.class));
    }

    @Test
    void startListWithoutParticipants_publishesNothing() throws Throwable {
        siteHasEvents(eventWithStartList());
        when(eventParser.getHeats(any())).thenReturn(List.of(heatOf()));

        service.update(COMPETITION_ID);

        verify(publisher, never()).publishEvent(any(Object.class));
    }

    @Test
    void newEventWithoutStartList_isStoredButNotDownloaded() throws Throwable {
        var newEvent = event();
        siteHasEvents(newEvent);

        service.update(COMPETITION_ID);

        verify(eventService).save(newEvent);
        assertThat(competition.getDays().get(0).getEvents()).containsExactly(newEvent);
        verify(downloader, times(1)).getDocument(anyString());
        verify(publisher, never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("a known event that got a start list is updated in place and its start list is parsed")
    void knownEventGetsStartList_isUpdatedAndParsed() throws Throwable {
        var storedEvent = event();
        var storedDay = day(1);
        storedDay.addEvent(storedEvent);
        competition.addDay(storedDay);
        var siteEvent = eventWithStartList();
        siteHasEvents(siteEvent);
        when(eventParser.getHeats(any())).thenReturn(List.of(heatOf(participant("Ivan", "Petrenko"))));

        service.update(COMPETITION_ID);

        assertThat(storedEvent).usingRecursiveComparison()
                .ignoringFields("id", "created", "updated", "heats", "day")
                .isEqualTo(siteEvent);
        assertThat(storedDay.getEvents()).containsExactly(storedEvent);
        verify(downloader).getDocument(siteEvent.getStartListUrl());
        verify(publisher).publishEvent(any(SubscribeEvent.class));
    }

    @Test
    @DisplayName("a known event that got a result link is updated and parsed again")
    void knownEventGetsResult_isUpdated() throws Throwable {
        var storedEvent = eventWithStartList();
        var storedDay = day(1);
        storedDay.addEvent(storedEvent);
        competition.addDay(storedDay);
        siteHasEvents(eventWithStartListAndResult());
        when(eventParser.getHeats(any())).thenReturn(List.of());

        service.update(COMPETITION_ID);

        assertThat(storedEvent.hasResultUrl()).isTrue();
        verify(eventParser).getHeats(any());
    }

    @Test
    void knownEventWithoutNewInformation_isNotParsedAgain() throws Throwable {
        var storedDay = day(1);
        storedDay.addEvent(eventWithStartList());
        competition.addDay(storedDay);
        siteHasEvents(eventWithStartList());

        service.update(COMPETITION_ID);

        verify(eventParser, never()).getHeats(any());
        verify(eventService, never()).save(any());
        verify(publisher, never()).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("a new event on a day that already has events is added to the day")
    void newEventOnDayWithEvents_isAddedToDay() throws Throwable {
        var storedDay = day(1);
        storedDay.addEvent(event("200m", "", ""));
        competition.addDay(storedDay);
        var newEvent = eventWithStartList();
        siteHasEvents(newEvent);
        when(eventParser.getHeats(any())).thenReturn(List.of());

        service.update(COMPETITION_ID);

        assertThat(storedDay.getEvents()).contains(newEvent).hasSize(2);
        verify(eventService).save(newEvent);
        verify(eventParser).getHeats(any());
    }

    @Test
    @DisplayName("a day renamed on the site keeps its identity: one day with the new label, no second day")
    void renamedDay_isUpdatedNotDuplicated() throws Throwable {
        var storedDay = day(1, "Day 3");
        storedDay.addEvent(eventWithStartList());
        competition.addDay(storedDay);
        siteHasEvents(eventWithStartList());

        service.update(COMPETITION_ID);

        assertThat(competition.getDays()).containsExactly(storedDay);
        assertThat(storedDay).usingRecursiveComparison()
                .ignoringFields("id", "created", "updated", "events", "competition")
                .isEqualTo(day(1));
    }

    @Test
    @DisplayName("a day whose events cannot be parsed is skipped, the update still succeeds")
    void eventParsingFailure_doesNotFailUpdate() throws Throwable {
        when(competitionParser.getUnsavedEvents(any(), any())).thenThrow(new IllegalStateException("bad markup"));

        service.update(COMPETITION_ID);

        assertThat(backoff.failures(COMPETITION_ID)).isZero();
        assertThat(competition.getFailedUpdateDays()).isZero();
        assertThat(competition.getDays()).hasSize(1);
    }

    @Test
    @DisplayName("an unavailable page is a counted failure, not an exception")
    void pageNotAvailable_countsFailure() throws Throwable {
        when(downloader.getDocument(anyString()))
                .thenThrow(new PageNotAvailableException(404, competition.getUrl(), null));

        service.update(COMPETITION_ID);

        assertThat(backoff.failures(COMPETITION_ID)).isEqualTo(1);
        assertThat(competition.getFailedUpdateDays()).isEqualTo(1);
    }
}
