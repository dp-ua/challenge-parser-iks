package com.dp_ua.iksparser.bot.abilities.response.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import com.dp_ua.iksparser.bot.abilities.infoview.ParticipantView;
import com.dp_ua.iksparser.bot.command.impl.CommandMenu;
import com.dp_ua.iksparser.dba.service.ParticipantService;

@ExtendWith(MockitoExtension.class)
class ResponseParticipantsMainTest {

    @Mock
    private ParticipantView participantView;
    @Mock
    private ParticipantService participantService;
    @InjectMocks
    private ResponseParticipantsMain response;

    @Test
    void textShowsCountThenSearchHint() {
        when(participantService.getCount()).thenReturn(5L);
        when(participantView.participantsInfo(5)).thenReturn("COUNT");
        when(participantView.getFindInfoText()).thenReturn("HINT");

        assertThat(response.messageText()).isEqualTo("COUNT\n\nHINT");
    }

    @Test
    void keyboardHasSearchRowAndMainMenuRow() {
        var search = List.of(new InlineKeyboardButton("find"));
        when(participantView.getParticipantsFindKeyboard()).thenReturn(search);

        var rows = response.keyboard().getKeyboard();

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0)).isEqualTo(search);
        assertThat(rows.get(1).get(0).getCallbackData()).isEqualTo(CommandMenu.getCallBackCommand());
    }
}
