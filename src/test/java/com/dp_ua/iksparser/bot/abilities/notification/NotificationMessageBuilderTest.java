package com.dp_ua.iksparser.bot.abilities.notification;

import static com.dp_ua.iksparser.testdata.NotificationTestUtils.TEST_CHAT_ID_1;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.TEST_COMPETITION_URL;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.TEST_EVENT_NAME;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.TEST_PARTICIPANT_NAME_1;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.TEST_PARTICIPANT_SURNAME_1;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createDay;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestCompetition;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestEvent;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestHeat;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestHeatLine;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestNotification;
import static com.dp_ua.iksparser.testdata.NotificationTestUtils.createTestParticipant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dp_ua.iksparser.bot.abilities.infoview.CompetitionView;
import com.dp_ua.iksparser.dba.entity.DayEntity;
import com.dp_ua.iksparser.dba.entity.EventEntity;
import com.dp_ua.iksparser.dba.entity.HeatEntity;
import com.dp_ua.iksparser.dba.entity.NotificationQueueEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

@ExtendWith(MockitoExtension.class)
class NotificationMessageBuilderTest {

    private static final String NO_RESULT = null;
    private static final String RESULT_URL = "http://example.com/results";
    private static final String DEFAULT_TIME = "10:00";

    @Mock
    CompetitionView competitionView;

    @InjectMocks
    NotificationMessageBuilder builder;

    @BeforeEach
    void stubCompetitionView() {
        when(competitionView.nameAndDate(any())).thenReturn("Чемпіонат України, 15.12.23");
        when(competitionView.area(any())).thenReturn("Київ");
    }

    /** Puts the event into the day, gives it a heat and a heat line of the participant, and queues a notification. */
    private static NotificationQueueEntity notificationIn(DayEntity day, EventEntity event,
                                                          ParticipantEntity participant, long id) {
        day.addEvent(event);
        event.setDay(day);
        var heat = createTestHeat();
        heat.setEvent(event);
        return notificationIn(heat, participant, id);
    }

    private static NotificationQueueEntity notificationIn(HeatEntity heat, ParticipantEntity participant, long id) {
        var notification = createTestNotification(TEST_CHAT_ID_1, participant, createTestHeatLine(participant, heat));
        notification.setId(id);
        return notification;
    }

    private static EventEntity event(String name, String time, String resultUrl) {
        return createTestEvent(name, time, resultUrl);
    }

    @Test
    void buildAggregatedMessages_shouldBuildSingleMessageForSingleNewEnrollment() {
        var competition = createTestCompetition();
        var day = createDay();
        competition.addDay(day);
        var notification = notificationIn(day, event(TEST_EVENT_NAME, DEFAULT_TIME, NO_RESULT),
                createTestParticipant(), 1L);

        var messages = builder.buildAggregatedMessages(Map.of(competition, List.of(notification)));

        assertThat(messages).hasSize(1);
        var message = messages.get(0);
        assertThat(message.getCompetition()).isEqualTo(competition);
        assertThat(message.getNotificationIds()).containsExactly(1L);
        assertThat(message.getText())
                .contains("Чемпіонат України")
                .contains(TEST_PARTICIPANT_SURNAME_1 + " " + TEST_PARTICIPANT_NAME_1)
                .contains(TEST_EVENT_NAME)
                .contains(TEST_COMPETITION_URL)
                .contains("Нові заявки:");
    }

    @Test
    void buildAggregatedMessages_shouldBuildSingleMessageForSingleResult() {
        var competition = createTestCompetition();
        var day = createDay();
        competition.addDay(day);
        var notification = notificationIn(day, event(TEST_EVENT_NAME, DEFAULT_TIME, RESULT_URL),
                createTestParticipant(), 1L);

        var messages = builder.buildAggregatedMessages(Map.of(competition, List.of(notification)));

        assertThat(messages).hasSize(1);
        var message = messages.get(0);
        assertThat(message.getCompetition()).isEqualTo(competition);
        assertThat(message.getNotificationIds()).containsExactly(1L);
        assertThat(message.getText())
                .contains("Чемпіонат України")
                .contains(TEST_PARTICIPANT_SURNAME_1 + " " + TEST_PARTICIPANT_NAME_1)
                .contains("Є результати:");
    }

    @Test
    void buildAggregatedMessages_shouldBuildSeparateMessagesForEnrollmentsAndResults() {
        var competition = createTestCompetition();
        var day = createDay();
        competition.addDay(day);
        var enrolled = notificationIn(day, event("50м вільний стиль", DEFAULT_TIME, NO_RESULT),
                createTestParticipant(), 1L);
        var withResult = notificationIn(day, event("100м вільний стиль", DEFAULT_TIME, RESULT_URL),
                createTestParticipant("Петро", "Петренко"), 2L);

        var messages = builder.buildAggregatedMessages(Map.of(competition, List.of(enrolled, withResult)));

        assertThat(messages).hasSize(2);
        var enrollmentMessage = messages.get(0);
        assertThat(enrollmentMessage.getText())
                .contains("Нові заявки:")
                .contains("50м вільний стиль")
                .contains(TEST_PARTICIPANT_SURNAME_1 + " " + TEST_PARTICIPANT_NAME_1);
        assertThat(enrollmentMessage.getNotificationIds()).containsExactly(1L);
        var resultMessage = messages.get(1);
        assertThat(resultMessage.getText())
                .contains("Є результати:")
                .contains("100м вільний стиль")
                .contains("Петренко Петро");
        assertThat(resultMessage.getNotificationIds()).containsExactly(2L);
    }

    @Test
    void buildAggregatedMessages_shouldSortEventsByDayAndTime() {
        var competition = createTestCompetition();
        var firstDay = createDay("День 1");
        var secondDay = createDay("День 2");
        competition.addDay(firstDay);
        competition.addDay(secondDay);
        var lateSecondDay = notificationIn(secondDay, event("Забіг 1", "10:00", NO_RESULT), createTestParticipant(), 1L);
        var lateFirstDay = notificationIn(firstDay, event("Забіг 2", "12:00", NO_RESULT), createTestParticipant(), 2L);
        var earlyFirstDay = notificationIn(firstDay, event("Забіг 3", "09:00", NO_RESULT), createTestParticipant(), 3L);

        var messages = builder.buildAggregatedMessages(
                Map.of(competition, List.of(lateSecondDay, lateFirstDay, earlyFirstDay)));

        assertThat(messages).hasSize(1);
        var text = messages.get(0).getText();
        assertThat(text.indexOf("Забіг 3")).isLessThan(text.indexOf("Забіг 2"));
        assertThat(text.indexOf("Забіг 2")).isLessThan(text.indexOf("Забіг 1"));
    }

    @Test
    void buildAggregatedMessages_shouldChunkLargeMessages() {
        var competition = createTestCompetition();
        var day = createDay();
        competition.addDay(day);
        var event = event(TEST_EVENT_NAME, DEFAULT_TIME, NO_RESULT);
        day.addEvent(event);
        event.setDay(day);
        var heat = createTestHeat();
        heat.setEvent(event);
        var notifications = new ArrayList<NotificationQueueEntity>();
        for (var i = 0; i < 100; i++) {
            var participant = createTestParticipant("Ім'я" + i, "Прізвище" + i);
            participant.setUrl("http://example.com/participant/" + i + "/very/long/url/to/increase/message/size");
            notifications.add(notificationIn(heat, participant, i));
        }

        var messages = builder.buildAggregatedMessages(Map.of(competition, notifications));

        assertThat(messages).hasSizeGreaterThan(1);
        for (var i = 0; i < messages.size() - 1; i++) {
            assertThat(messages.get(i).getText()).contains("продовження в наступному повідомленні");
        }
        assertThat(messages.get(messages.size() - 1).getText()).doesNotContain("продовження в наступному повідомленні");
        for (var message : messages) {
            assertThat(message.getText()).contains("Нові заявки:");
        }
        assertThat(messages.stream().flatMap(m -> m.getNotificationIds().stream())).hasSize(100);
    }

    @Test
    void buildAggregatedMessages_shouldHandleMultipleCompetitions() {
        var first = createTestCompetition("Чемпіонат 1");
        var firstDay = createDay();
        first.addDay(firstDay);
        var second = createTestCompetition("Чемпіонат 2");
        var secondDay = createDay();
        second.addDay(secondDay);
        var firstNotification = notificationIn(firstDay, event(TEST_EVENT_NAME, DEFAULT_TIME, NO_RESULT),
                createTestParticipant(), 1L);
        var secondNotification = notificationIn(secondDay, event(TEST_EVENT_NAME, DEFAULT_TIME, RESULT_URL),
                createTestParticipant(), 2L);

        var messages = builder.buildAggregatedMessages(
                Map.of(first, List.of(firstNotification), second, List.of(secondNotification)));

        assertThat(messages).hasSize(2);
        assertThat(messages.stream().map(NotificationMessage::getCompetition)).containsExactlyInAnyOrder(first, second);
    }

}
