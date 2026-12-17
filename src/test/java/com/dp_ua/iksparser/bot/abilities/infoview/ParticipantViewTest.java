package com.dp_ua.iksparser.bot.abilities.infoview;

import static com.dp_ua.iksparser.bot.Icon.ATHLETE;
import static com.dp_ua.iksparser.bot.Icon.AREA;
import static com.dp_ua.iksparser.bot.Icon.BIRTHDAY;
import static com.dp_ua.iksparser.bot.Icon.getIconicNumber;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;

import com.dp_ua.iksparser.bot.command.impl.participants.CommandParticipantDetails;
import com.dp_ua.iksparser.bot.command.impl.participants.CommandParticipants;
import com.dp_ua.iksparser.bot.command.impl.participants.CommandShowFindAllParticipants;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;

class ParticipantViewTest {

    private static final String URL = "https://example.com/athlete 1";
    private static final String ENCODED_URL = "https://example.com/athlete%201";

    private final ParticipantView view = new ParticipantView();

    private static ParticipantEntity withUrl(String url) {
        return participant("Kolya", "Targetov", "2005", "Kyiv", "Dynamo", url);
    }

    @Test
    void participantWithoutProfileIsShownAsPlainText() {
        var text = view.info(withUrl(""));

        assertThat(text).isEqualTo(ATHLETE + "Targetov Kolya 2005" + BIRTHDAY + "\n   " + AREA + "Kyiv, Dynamo");
    }

    @Test
    void participantWithProfileIsShownAsLinkWithEncodedUrl() {
        var text = view.info(withUrl(URL));

        assertThat(text).isEqualTo("[" + ATHLETE + "Targetov Kolya ](" + ENCODED_URL + ") 2005" + BIRTHDAY
                + "\n   " + AREA + "Kyiv, Dynamo");
    }

    @Test
    void markdownCharactersOfTheNameAreRemoved() {
        var text = view.info(participant("Ko_lya", "Tar*get[ov]", "2005", "Kyiv", "Dynamo", ""));

        assertThat(text).startsWith(ATHLETE + "Targetov Kolya ");
    }

    @Test
    void profileButtonExistsOnlyWhenTheParticipantHasUrl() {
        assertThat(view.getParticipantProfileButtonLink(withUrl(""))).isEmpty();

        var button = view.getParticipantProfileButtonLink(withUrl(URL));

        assertThat(button).isPresent();
        assertThat(button.get().getUrl()).isEqualTo(ENCODED_URL);
    }

    @Test
    void listIsNumberedInOrder() {
        var page = new PageImpl<>(List.of(withUrl(""), participant("Petro", "Ivanenko", "2000", "Lviv", "Karpaty", "")));

        var text = view.getParticipantsInfoList(page);

        assertThat(text).isEqualTo(
                getIconicNumber(1) + view.info(page.getContent().get(0)) + "\n"
                        + getIconicNumber(2) + view.info(page.getContent().get(1)) + "\n");
    }

    @Test
    void keyboardHasOneButtonPerParticipantFiveInARow() {
        var participants = new java.util.ArrayList<ParticipantEntity>();
        for (var i = 1; i <= 7; i++) {
            participants.add(participant(i));
        }
        participants.forEach(p -> {
            p.setRegion("");
            p.setTeam("");
        });

        var keyboard = view.getParticipantsKeyboard(new PageImpl<>(participants)).getKeyboard();

        assertThat(keyboard).hasSize(2);
        assertThat(keyboard.get(0)).hasSize(ParticipantView.ROW_LIMIT_BUTTON);
        assertThat(keyboard.get(1)).hasSize(2);
        assertThat(keyboard.get(1).get(1).getCallbackData()).isEqualTo(CommandParticipantDetails.getCallbackCommand(0, 7));
        assertThat(keyboard.get(0).get(0).getText()).isEqualTo(getIconicNumber(1) + " Targetov Kolya");
    }

    @Test
    void emptyPageGivesEmptyKeyboard() {
        assertThat(view.getParticipantsKeyboard(new PageImpl<ParticipantEntity>(List.of())).getKeyboard()).isEmpty();
    }

    @Test
    void showParticipantsKeyboardLeadsToTheList() {
        var keyboard = view.getShowParticipantsKeyboard().getKeyboard();

        assertThat(keyboard).hasSize(1);
        assertThat(keyboard.get(0).get(0).getCallbackData()).isEqualTo(CommandParticipants.getCallbackCommand());
    }

    @Test
    void findKeyboardStartsTheSearchFromTheFirstPage() {
        var row = view.getParticipantsFindKeyboard();

        assertThat(row).hasSize(1);
        assertThat(row.get(0).getCallbackData()).isEqualTo(CommandShowFindAllParticipants.getCallbackCommand(0, ""));
    }

    @Test
    void countAndNoticeTexts() {
        assertThat(view.participantsInfo(12)).isEqualTo(ATHLETE + "Всього атлетів в базі: *12*\n");
        assertThat(view.subscribedNoticeLine()).endsWith("Ви підписані на цього спортсмена\n");
        assertThat(view.getFindInfoText()).contains("за прізвищем та ім'ям");
    }
}
