package com.dp_ua.iksparser.bot.abilities.infoview;

import com.dp_ua.iksparser.bot.command.impl.subscribe.CommandSubscriptionsList;
import com.dp_ua.iksparser.dba.entity.EventEntity;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.EventTestUtils.event;
import static com.dp_ua.iksparser.testdata.EventTestUtils.eventWithStartListAndResult;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heat;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatLine;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static com.dp_ua.iksparser.testdata.SubscriberTestUtils.subscriber;
import static com.dp_ua.iksparser.service.MessageCreator.END_LINE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionViewTest {

    private static final String HAS_RESULT_TITLE = "Є результати змагання:";
    private static final String NEW_ENROLL_TITLE = "Нова заявка в івентах:";
    private static final String RESULT_MARKER = "[RESULT]";
    private static final String ENROLLED_MARKER = "[ENROLLED]";

    @Mock
    private CompetitionView competitionView;
    @Mock
    private HeatLineView heatLineView;
    @Mock
    private ParticipantView participantView;

    private SubscriptionView view;

    @BeforeEach
    void setUp() {
        view = new SubscriptionView(competitionView, heatLineView, participantView);
    }

    private HeatLineEntity enrolledLine() {
        return lineWithMarker(event(), ENROLLED_MARKER);
    }

    private HeatLineEntity lineWithResult() {
        return lineWithMarker(eventWithStartListAndResult(), RESULT_MARKER);
    }

    private HeatLineEntity lineWithMarker(EventEntity event, String marker) {
        var heat = heat();
        heat.setEvent(event);
        var line = heatLine(participant(), 1);
        line.setHeat(heat);
        when(heatLineView.info(line)).thenReturn(marker);
        return line;
    }

    @Test
    void resultsGroupComesBeforeNewEnrollmentsAndHoldsOnlyItsLines() {
        var text = view.info(participant(), List.of(enrolledLine(), lineWithResult()), competition());

        assertThat(text).contains(HAS_RESULT_TITLE, NEW_ENROLL_TITLE);
        assertThat(text.indexOf(HAS_RESULT_TITLE)).isLessThan(text.indexOf(RESULT_MARKER));
        assertThat(text.indexOf(RESULT_MARKER)).isLessThan(text.indexOf(NEW_ENROLL_TITLE));
        assertThat(text.indexOf(NEW_ENROLL_TITLE)).isLessThan(text.indexOf(ENROLLED_MARKER));
    }

    @Test
    void emptyGroupsAreSkipped() {
        var text = view.info(participant(), List.of(enrolledLine()), competition());

        assertThat(text).contains(NEW_ENROLL_TITLE).doesNotContain(HAS_RESULT_TITLE);
    }

    @Test
    void headerShowsParticipantAndCompetitionInfo() {
        when(participantView.info(participant())).thenReturn("PARTICIPANT");
        when(competitionView.info(competition())).thenReturn("COMPETITION");

        var text = view.info(participant(), List.of(), competition());

        assertThat(text).contains("Ви підписані на учасника").contains("PARTICIPANT")
                .contains("Приймає участь у змаганнях: COMPETITION");
    }

    @Test
    void subscribeAndUnsubscribeButtonsKeepTheCallback() {
        var subscribe = view.buttonSubscribe("/sub");
        var unsubscribe = view.buttonUnsubscribe("/unsub");

        assertThat(subscribe.getCallbackData()).isEqualTo("/sub");
        assertThat(subscribe.getText()).endsWith("Підписатись");
        assertThat(unsubscribe.getCallbackData()).isEqualTo("/unsub");
        assertThat(unsubscribe.getText()).endsWith("Відписатись");
    }

    @Test
    void oneSubscriptionIsCountedInSingular() {
        assertThat(view.subscriptionsDetails(1)).contains("*1*").contains("_атлета_");
    }

    @Test
    void severalSubscriptionsAreCountedInPlural() {
        assertThat(view.subscriptionsDetails(3)).contains("*3*").contains("_атлетів_");
    }

    @Test
    void subscriptionsTextExplainsAndCountsSubscriptions() {
        var subscriptions = List.of(subscriber("1", participant()), subscriber("1", participant("Petro", "Ivanenko")));

        var text = view.subscriptions(subscriptions);

        assertThat(text).isEqualTo(view.whatIsSubscriptions() + END_LINE + view.subscriptionsDetails(2));
    }

    @Test
    void keyboardOpensTheFirstPageOfSubscriptions() {
        var keyboard = view.getSubscriptionsKeyboard().getKeyboard();

        assertThat(keyboard).hasSize(1);
        assertThat(keyboard.get(0).get(0).getCallbackData()).isEqualTo(CommandSubscriptionsList.getCallBackCommand(0));
    }
}
