package com.dp_ua.iksparser.bot.abilities.response.content;

import com.dp_ua.iksparser.bot.Icon;
import com.dp_ua.iksparser.bot.abilities.infoview.ParticipantView;
import com.dp_ua.iksparser.bot.command.impl.participants.CommandShowFindAllParticipants;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResponseShowAllParticipantsTest {

    private static final String PARTICIPANTS_INFO = "[participants]";
    private static final String SEARCH = "Tar";

    @Mock
    private ParticipantView participantView;

    private ResponseShowAllParticipants response;

    @BeforeEach
    void setUp() {
        response = new ResponseShowAllParticipants(participantView);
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
    void textShowsSearchStringAndPagePosition() {
        var page = page(1, 3);
        when(participantView.getParticipantsInfoList(page)).thenReturn(PARTICIPANTS_INFO);

        var text = response.messageText(page, SEARCH);

        assertThat(text).isEqualTo(
                Icon.FIND + "Результати пошуку: *" + SEARCH + "*\n\n" + PARTICIPANTS_INFO + "\n"
                        + "Cторінка *2* із *3*");
    }

    @Test
    void textWithoutSearchStringExplainsHowToSearch() {
        var page = page(0, 1);
        when(participantView.getParticipantsInfoList(page)).thenReturn(PARTICIPANTS_INFO);

        var text = response.messageText(page);

        assertThat(text).isEqualTo(
                Icon.FIND + "Результати пошуку: **\n\n" + PARTICIPANTS_INFO + "\n"
                        + "_Для пошуку по імені або прізвищу введіть їх(або частину) у поле чату та відправте повідомлення_\n\n"
                        + "Cторінка *1* із *1*");
    }

    @Test
    void textRequiresThePage() {
        assertThatThrownBy(() -> response.messageText())
                .isInstanceOf(java.util.NoSuchElementException.class);
    }

    @Test
    void middlePageKeyboardStartsWithBothNavigationButtonsKeepingTheSearch() {
        var page = page(1, 3);
        when(participantView.getParticipantsKeyboard(any())).thenReturn(participantsKeyboard());

        var rows = response.keyboard(page, SEARCH).getKeyboard();

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).stream().map(InlineKeyboardButton::getCallbackData)).containsExactly(
                CommandShowFindAllParticipants.getCallbackCommand(0, SEARCH),
                CommandShowFindAllParticipants.getCallbackCommand(2, SEARCH));
        assertThat(rows.get(1).get(0).getText()).isEqualTo("participant");
    }

    @Test
    void singlePageKeyboardHasEmptyNavigationRow() {
        var page = page(0, 1);
        when(participantView.getParticipantsKeyboard(any())).thenReturn(participantsKeyboard());

        var rows = response.keyboard(page).getKeyboard();

        assertThat(rows.get(0)).isEmpty();
    }

    @Test
    void firstPageOfManyHasOnlyNextButtonWithEmptySearch() {
        var page = page(0, 3);
        when(participantView.getParticipantsKeyboard(any())).thenReturn(participantsKeyboard());

        var rows = response.keyboard(page).getKeyboard();

        assertThat(rows.get(0).stream().map(InlineKeyboardButton::getCallbackData))
                .containsExactly(CommandShowFindAllParticipants.getCallbackCommand(1, ""));
    }
}
