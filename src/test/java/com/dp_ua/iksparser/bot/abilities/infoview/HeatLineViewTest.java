package com.dp_ua.iksparser.bot.abilities.infoview;

import static com.dp_ua.iksparser.bot.Icon.MARK;
import static com.dp_ua.iksparser.testdata.EventTestUtils.event;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heat;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatLine;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

@ExtendWith(MockitoExtension.class)
class HeatLineViewTest {

    private static final String EVENT_TEXT = "EVENT";

    @Mock
    private EventView eventView;
    private HeatLineView view;

    @BeforeEach
    void setUp() {
        view = new HeatLineView(eventView);
    }

    private HeatLineEntity line(ParticipantEntity participant, int lane, String bib) {
        var heat = heat();
        var event = event();
        heat.setEvent(event);
        var line = heatLine(participant, lane);
        line.setHeat(heat);
        line.setBib(bib);
        lenient().when(eventView.info(event)).thenReturn(EVENT_TEXT);
        return line;
    }

    @Test
    void lineShowsEventHeatLaneAndBib() {
        var text = view.info(line(participant(), 3, "77"));

        assertThat(text).isEqualTo(MARK + " EVENT, Heat 1, д.3,bib.77\n");
    }

    @Test
    void listHoldsOnlyLinesOfTheParticipantWithoutDuplicates() {
        var kolya = participant();
        var other = participant("Petro", "Ivanenko");
        var first = line(kolya, 1, "7");
        var duplicate = line(kolya, 1, "7");
        var foreign = line(other, 2, "8");

        var info = view.heatLinesListInfo(kolya, List.of(first, duplicate, foreign));

        assertThat(info).containsExactly(MARK + " EVENT, Heat 1, д.1,bib.7\n");
    }
}
