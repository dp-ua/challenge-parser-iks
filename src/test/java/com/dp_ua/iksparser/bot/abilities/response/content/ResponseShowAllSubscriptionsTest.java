package com.dp_ua.iksparser.bot.abilities.response.content;

import com.dp_ua.iksparser.bot.Icon;
import com.dp_ua.iksparser.bot.abilities.infoview.ParticipantView;
import com.dp_ua.iksparser.bot.command.impl.subscribe.CommandSubscriptionsList;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.util.ArrayList;
import java.util.List;

import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResponseShowAllSubscriptionsTest {

    @Mock
    private ParticipantView participantView;

    private ResponseShowAllSubscriptions response;

    @BeforeEach
    void setUp() {
        response = new ResponseShowAllSubscriptions(participantView);
    }

    private static Page<ParticipantEntity> page(int number, long total) {
        return new PageImpl<>(List.of(participant()), PageRequest.of(number, 1), total);
    }

    private static InlineKeyboardMarkup participantsKeyboard() {
        var keyboard = new InlineKeyboardMarkup();
        var rows = new ArrayList<List<InlineKeyboardButton>>();
        var button = new InlineKeyboardButton();
        button.setText("participant");
        rows.add(new ArrayList<>(List.of(button)));
        keyboard.setKeyboard(rows);
        return keyboard;
    }

    @Test
    void textListsSubscriptionsAndPagePosition() {
        var page = page(1, 3);
        when(participantView.getParticipantsInfoList(page)).thenReturn("[participants]");

        assertThat(response.messageText(page)).isEqualTo(
                Icon.STAR + " Ви підписані на: \n\n[participants]\nCторінка *2* із *3*");
    }

    @Test
    void keyboardIsNavigationThenParticipantsThenMenuButton() {
        var page = page(1, 3);
        when(participantView.getParticipantsKeyboard(any())).thenReturn(participantsKeyboard());

        var rows = response.keyboard(page).getKeyboard();

        assertThat(rows).hasSize(3);
        assertThat(rows.get(0).stream().map(InlineKeyboardButton::getCallbackData)).containsExactly(
                CommandSubscriptionsList.getCallBackCommand(0), CommandSubscriptionsList.getCallBackCommand(2));
        assertThat(rows.get(1).get(0).getText()).isEqualTo("participant");
        assertThat(rows.get(2).get(0).getText()).isEqualTo(Icon.MENU + " Меню");
    }

    @Test
    void singlePageKeyboardHasEmptyNavigationRow() {
        when(participantView.getParticipantsKeyboard(any())).thenReturn(participantsKeyboard());

        var rows = response.keyboard(page(0, 1)).getKeyboard();

        assertThat(rows.get(0)).isEmpty();
    }
}
