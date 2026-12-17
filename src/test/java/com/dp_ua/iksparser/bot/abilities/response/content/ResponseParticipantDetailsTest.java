package com.dp_ua.iksparser.bot.abilities.response.content;

import static com.dp_ua.iksparser.bot.abilities.response.content.ResponseParticipantDetails.TEXT_DIDNT_TAKE_PART_IN_COMPETITIONS;
import static com.dp_ua.iksparser.bot.abilities.response.content.ResponseParticipantDetails.TEXT_TOOK_PART_IN_COMPETITIONS;
import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import com.dp_ua.iksparser.bot.abilities.action.ActionType;
import com.dp_ua.iksparser.bot.abilities.infoview.CompetitionView;
import com.dp_ua.iksparser.bot.abilities.infoview.ParticipantView;
import com.dp_ua.iksparser.bot.abilities.infoview.SubscriptionView;
import com.dp_ua.iksparser.bot.command.impl.CommandMenu;
import com.dp_ua.iksparser.bot.command.impl.participants.CommandParticipantDetails;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

@ExtendWith(MockitoExtension.class)
class ResponseParticipantDetailsTest {

    private static final long PARTICIPANT_ID = 9;

    @Mock
    private ParticipantView participantView;
    @Mock
    private CompetitionView competitionView;
    @Mock
    private SubscriptionView subscriptionView;
    @InjectMocks
    private ResponseParticipantDetails response;

    private ParticipantEntity participant;

    @BeforeEach
    void setUp() {
        participant = participant(PARTICIPANT_ID);
        lenient().when(participantView.info(participant)).thenReturn("PARTICIPANT");
        lenient().when(participantView.subscribedNoticeLine()).thenReturn("SUBSCRIBED\n");
        lenient().when(participantView.getParticipantProfileButtonLink(participant)).thenReturn(Optional.empty());
        lenient().when(subscriptionView.buttonSubscribe(anyString())).thenAnswer(i -> button("sub", i.getArgument(0)));
        lenient().when(subscriptionView.buttonUnsubscribe(anyString())).thenAnswer(i -> button("unsub", i.getArgument(0)));
        lenient().when(competitionView.icon(any())).thenReturn(Optional.empty());
        lenient().when(competitionView.participantInCompetitionButton(anyString(), any(), any()))
                .thenAnswer(i -> button(i.getArgument(0), "competition"));
    }

    private static InlineKeyboardButton button(String text, String callback) {
        return InlineKeyboardButton.builder().text(text).callbackData(callback).build();
    }

    private static PageImpl<CompetitionEntity> page(int number, int total, List<CompetitionEntity> content) {
        return new PageImpl<>(content, PageRequest.of(number, 1), total);
    }

    private static List<CompetitionEntity> competitions() {
        return List.of(competition(1));
    }

    @Test
    void participantWithoutCompetitionsIsToldSo() {
        var text = response.messageText(participant, page(0, 0, List.of()), false);

        assertThat(text).contains("PARTICIPANT").contains(TEXT_DIDNT_TAKE_PART_IN_COMPETITIONS)
                .doesNotContain(TEXT_TOOK_PART_IN_COMPETITIONS).doesNotContain("SUBSCRIBED");
    }

    @Test
    void competitionsAreListedWithNumbersAndPageInfo() {
        var competitions = competitions();
        when(competitionView.listWithNumbers(competitions)).thenReturn("LIST");

        var text = response.messageText(participant, page(1, 3, competitions), false);

        assertThat(text).contains(TEXT_TOOK_PART_IN_COMPETITIONS + "\n\nLIST").contains("*2*").contains("*3*");
    }

    @Test
    void subscribedParticipantStartsWithTheNotice() {
        var text = response.messageText(participant, page(0, 0, List.of()), true);

        assertThat(text).startsWith("SUBSCRIBED\n");
    }

    @Test
    void middlePageHasPreviousAndNextButtons() {
        var rows = response.keyboard(participant, page(1, 3, competitions()), false).getKeyboard();

        assertThat(rows.get(0)).extracting(InlineKeyboardButton::getCallbackData).containsExactly(
                CommandParticipantDetails.getCallbackCommand(0, PARTICIPANT_ID),
                CommandParticipantDetails.getCallbackCommand(2, PARTICIPANT_ID));
    }

    @Test
    void singlePageHasNoNavigationButtons() {
        var rows = response.keyboard(participant, page(0, 1, competitions()), false).getKeyboard();

        assertThat(rows.get(0)).isEmpty();
    }

    @Test
    void notSubscribedParticipantGetsSubscribeButtonWithCurrentPage() {
        var rows = response.keyboard(participant, page(1, 3, competitions()), false).getKeyboard();

        assertThat(rows.get(2)).containsExactly(button("sub",
                CommandParticipantDetails.getCallbackCommand(1, PARTICIPANT_ID, ActionType.SUB)));
    }

    @Test
    void subscribedParticipantGetsUnsubscribeButton() {
        var rows = response.keyboard(participant, page(0, 1, competitions()), true).getKeyboard();

        assertThat(rows.get(2)).containsExactly(button("unsub",
                CommandParticipantDetails.getCallbackCommand(0, PARTICIPANT_ID, ActionType.UNS)));
    }

    @Test
    void profileRowHoldsTheLinkWhenTheParticipantHasOne() {
        var link = button("profile", "x");
        when(participantView.getParticipantProfileButtonLink(participant)).thenReturn(Optional.of(link));

        var rows = response.keyboard(participant, page(0, 1, competitions()), false).getKeyboard();

        assertThat(rows.get(1)).containsExactly(link);
    }

    @Test
    void everyCompetitionHasANumberedButtonAndTheLastRowIsBack() {
        var rows = response.keyboard(participant, page(0, 1, competitions()), false).getKeyboard();

        assertThat(rows.get(3)).hasSize(1);
        assertThat(rows.get(3).get(0).getText()).endsWith(" Test competition");
        assertThat(rows.get(4).get(0).getCallbackData()).isEqualTo(CommandMenu.getCallBackCommand());
    }

    @Test
    void withoutCompetitionsThereAreNoCompetitionButtons() {
        var rows = response.keyboard(participant, page(0, 0, List.of()), false).getKeyboard();

        assertThat(rows.get(3)).isEmpty();
    }

    @Test
    void wrongNumberOfArgumentsIsRejected() {
        assertThatThrownBy(() -> response.getContainer(participant, false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void argumentsInWrongOrderAreRejected() {
        assertThatThrownBy(() -> response.getContainer(page(0, 0, List.of()), false, participant))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ParticipantEntity");
    }

    @Test
    void nonBooleanSubscribedFlagIsRejected() {
        assertThatThrownBy(() -> response.getContainer(participant, page(0, 0, List.of()), "maybe"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("true");
    }
}
