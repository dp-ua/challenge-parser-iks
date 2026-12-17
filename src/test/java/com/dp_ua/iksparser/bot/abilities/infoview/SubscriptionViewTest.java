package com.dp_ua.iksparser.bot.abilities.infoview;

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
}
