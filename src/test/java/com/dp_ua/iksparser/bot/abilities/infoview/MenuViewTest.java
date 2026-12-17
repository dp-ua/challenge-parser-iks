package com.dp_ua.iksparser.bot.abilities.infoview;

import com.dp_ua.iksparser.bot.Icon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MenuViewTest {

    @Mock
    private CompetitionView competitionView;
    @Mock
    private ParticipantView participantView;
    @Mock
    private SubscriptionView subscriptionView;

    private MenuView view;

    @BeforeEach
    void setUp() {
        view = new MenuView(competitionView, participantView, subscriptionView);
    }

    private static InlineKeyboardMarkup keyboardWithButton(String text) {
        var button = new InlineKeyboardButton();
        button.setText(text);
        var keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(List.of(List.of(button)));
        return keyboard;
    }

    @Test
    void mainMenuPutsThreeInfoBlocksInOrderBetweenIntroAndHint() {
        var menu = view.mainMenu("[competitions]", "[athletes]", "[subscriptions]");

        assertThat(menu).isEqualTo(
                "В боті ви зможете знайти інформацію по змаганнях, що проводяться Федерацією легкої атлетики України.\n\n"
                        + "_Інформація про змагання:_\n[competitions]\n"
                        + "_Інформація про атлетів:_\n[athletes]\n"
                        + "_Підписки:_\n[subscriptions]\n\n"
                        + "Виберіть пункт меню для отримання інформації.");
    }

    @Test
    void menuButtonsJoinCompetitionAthleteAndSubscriptionRowsInThatOrder() {
        when(competitionView.getCompetitionsKeyboard()).thenReturn(keyboardWithButton("competitions"));
        when(participantView.getShowParticipantsKeyboard()).thenReturn(keyboardWithButton("athletes"));
        when(subscriptionView.getSubscriptionsKeyboard()).thenReturn(keyboardWithButton("subscriptions"));

        var rows = view.menuButtons().getKeyboard();

        assertThat(rows.stream().map(row -> row.get(0).getText()))
                .containsExactly("competitions", "athletes", "subscriptions");
    }

    @Test
    void startTextGreetsWithBotLinkAndListsWhatBotKnows() {
        var text = view.startText("IKS", "https://t.me/bot");

        assertThat(text).isEqualTo(
                "Вітаю, мене звуть [IKS " + Icon.ROBOT + "](https://t.me/bot)\n\n"
                        + "Я допоможу тобі знайти інформацію про\n"
                        + "   " + Icon.EVENT + " змагання\n"
                        + "   " + Icon.ATHLETE + " спортсменів\n"
                        + "   " + Icon.COACH + " та тренерів\n\n"
                        + "Для початку роботи скористайся кнопкою меню " + Icon.MENU);
    }

    @Test
    void startButtonsHaveOnlyTheMenuButton() {
        var rows = view.startButtons().getKeyboard();

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).hasSize(1);
        assertThat(rows.get(0).get(0).getText()).isEqualTo(Icon.MENU + " Меню");
        assertThat(rows.get(0).get(0).getCallbackData()).isEqualTo("/menu");
    }
}
