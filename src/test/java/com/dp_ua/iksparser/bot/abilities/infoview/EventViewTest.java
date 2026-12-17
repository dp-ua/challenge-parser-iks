package com.dp_ua.iksparser.bot.abilities.infoview;

import static com.dp_ua.iksparser.bot.Icon.RESULT;
import static com.dp_ua.iksparser.testdata.DayTestUtils.day;
import static com.dp_ua.iksparser.testdata.EventTestUtils.RESULT_URL;
import static com.dp_ua.iksparser.testdata.EventTestUtils.START_LIST_URL;
import static com.dp_ua.iksparser.testdata.EventTestUtils.event;
import static com.dp_ua.iksparser.testdata.EventTestUtils.eventWithStartList;
import static com.dp_ua.iksparser.testdata.EventTestUtils.eventWithStartListAndResult;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.dp_ua.iksparser.dba.entity.EventEntity;

class EventViewTest {

    private static final String DAY_AND_TIME = "Day 1, 10:00, ";

    private final EventView view = new EventView();

    private static EventEntity onDay(EventEntity event) {
        event.setDay(day(1));
        return event;
    }

    @Test
    void notFilledEventIsShownAsPlainTextWithoutLinks() {
        assertThat(view.info(onDay(event()))).isEqualTo(DAY_AND_TIME + "100m, Final");
    }

    @Test
    void eventWithStartListLinksTheNameToTheStartList() {
        assertThat(view.info(onDay(eventWithStartList())))
                .isEqualTo(DAY_AND_TIME + "[100m, Men, Final](" + START_LIST_URL + ")");
    }

    @Test
    void eventWithResultLinksTheNameToTheResultAndAddsResultLink() {
        assertThat(view.info(onDay(eventWithStartListAndResult())))
                .isEqualTo(DAY_AND_TIME + "[100m, Men, Final](" + RESULT_URL + ") [" + RESULT + "](" + RESULT_URL + ")");
    }
}
