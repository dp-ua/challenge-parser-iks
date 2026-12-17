package com.dp_ua.iksparser.bot.abilities.response;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;

import com.dp_ua.iksparser.bot.abilities.response.content.ResponseParticipantsMain;

class ResponseContentFactoryTest {

    private final ApplicationContext context = mock(ApplicationContext.class);

    @Test
    void generatorOfTheTypeIsTakenFromTheContext() {
        var generator = mock(ResponseParticipantsMain.class);
        when(context.getBean(ResponseParticipantsMain.class)).thenReturn(generator);
        var factory = new ResponseContentFactory(context,
                Map.of(ResponseType.PARTICIPANTS_VIEW_MAIN, ResponseParticipantsMain.class));

        assertThat(factory.getContentForResponse(ResponseType.PARTICIPANTS_VIEW_MAIN)).isSameAs(generator);
    }

    @Test
    void unknownTypeIsAnError() {
        var factory = new ResponseContentFactory(context, Map.of());

        assertThatThrownBy(() -> factory.getContentForResponse(ResponseType.MENU))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MENU");
    }
}
