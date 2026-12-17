package com.dp_ua.iksparser.bot.abilities.response.content.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.NoSuchElementException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

import com.dp_ua.iksparser.bot.abilities.infoview.MenuView;

@ExtendWith(MockitoExtension.class)
class ResponseMenuTest {

    @Mock
    private MenuView menuView;
    @InjectMocks
    private ResponseMenu response;

    @Test
    void textIsBuiltFromCompetitionsParticipantsAndSubscriptionsInfoInThisOrder() {
        when(menuView.mainMenu("competitions", "participants", "subscriptions")).thenReturn("MENU");

        assertThat(response.messageText("competitions", "participants", "subscriptions")).isEqualTo("MENU");
    }

    @Test
    void missingInfoIsAnError() {
        assertThatThrownBy(() -> response.messageText("competitions", "participants"))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void keyboardIsTheMenuButtons() {
        var buttons = mock(InlineKeyboardMarkup.class);
        when(menuView.menuButtons()).thenReturn(buttons);

        assertThat(response.keyboard()).isSameAs(buttons);
    }
}
