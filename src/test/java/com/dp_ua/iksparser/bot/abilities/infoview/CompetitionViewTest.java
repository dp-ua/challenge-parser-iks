package com.dp_ua.iksparser.bot.abilities.infoview;

import com.dp_ua.iksparser.bot.Icon;
import com.dp_ua.iksparser.bot.command.impl.competition.CommandCompetition;
import com.dp_ua.iksparser.bot.command.impl.competition.CommandCompetitions;
import com.dp_ua.iksparser.bot.command.impl.participants.CommandShowHeatLinesInCompetitionForParticipant;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionListAction;
import com.dp_ua.iksparser.dba.dto.CompetitionFilter;
import com.dp_ua.iksparser.dba.dto.CompetitionFilter.FilledMode;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.CompetitionStatus;
import com.dp_ua.iksparser.service.YearRange;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.util.List;

import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.DayTestUtils.day;
import static com.dp_ua.iksparser.testdata.EventTestUtils.event;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heat;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatOf;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;

class CompetitionViewTest {

    private static final String COUNTRY = "UKR";
    private static final String CITY = "Kyiv";
    private static final String BEGIN = "01.01.2023";
    private static final String END = "05.01.2023";

    private final CompetitionView view = new CompetitionView();

    private static CompetitionEntity placedCompetition(long id) {
        var competition = competition(id, "Cup", BEGIN, END, "https://example.com/c/" + id);
        competition.setCountry(COUNTRY);
        competition.setCity(CITY);
        return competition;
    }

    private static List<String> texts(List<InlineKeyboardButton> row) {
        return row.stream().map(InlineKeyboardButton::getText).toList();
    }

    private static List<String> callbacks(List<InlineKeyboardButton> row) {
        return row.stream().map(InlineKeyboardButton::getCallbackData).toList();
    }

    @Test
    @DisplayName("info shows name, dates with status icon, place and a link, one block per line")
    void infoShowsAllLines() {
        var competition = placedCompetition(1);
        competition.setStatus(CompetitionStatus.C_IN_PROGRESS.getName());

        var info = view.info(competition);

        assertThat(info).isEqualTo(
                "_Cup_\n"
                        + "  " + Icon.CALENDAR + "_ Дата: _" + BEGIN + " - " + END + " " + Icon.RED_CIRCLE + "\n"
                        + "  " + Icon.AREA + "_ Місце проведення: _" + COUNTRY + ", *" + CITY + "*"
                        + "  [посилання" + Icon.URL + "](https://example.com/c/1)\n");
    }

    @ParameterizedTest
    @CsvSource({
            "Скасовано,GRAY_CIRCLE",
            "Заплановано,BLUE_CIRCLE",
            "Відбудеться,GREEN_CIRCLE",
            "Проводиться,RED_CIRCLE",
            "Завершено,LIGHT_GRAY_CIRCLE"
    })
    void iconFollowsStatus(String status, Icon expected) {
        var competition = placedCompetition(1);
        competition.setStatus(status);

        assertThat(view.icon(competition)).contains(expected);
    }

    @Test
    void unknownOrMissingStatusHasNoIcon() {
        var competition = placedCompetition(1);

        competition.setStatus("something new");
        assertThat(view.icon(competition)).isEmpty();

        competition.setStatus(null);
        assertThat(view.icon(competition)).isEmpty();
        assertThat(view.date(competition)).doesNotContain(Icon.RED_CIRCLE.toString());
    }

    @Test
    void linkIsOmittedWithoutUrl() {
        var competition = placedCompetition(1);
        competition.setUrl("");

        assertThat(view.link(competition)).isEmpty();
    }

    @Test
    void notFilledInfoWarnsThatThereAreNoDetails() {
        assertThat(view.notFilledInfo()).isEqualTo(
                Icon.WARNING + " \nДетальна інформація про змагання відсутня " + Icon.WARNING + "\n");
    }

    @Test
    void detailsCountDaysDistinctParticipantsEventsAndHeats() {
        var first = participant("Ivan", "First");
        var second = participant("Petro", "Second");
        var competition = placedCompetition(1);
        var firstDay = day(1);
        var secondDay = day(2);
        var firstEvent = event();
        var secondEvent = event();
        // the same participant starts in two heats and must be counted once
        firstEvent.addHeat(heatOf(first, second));
        secondEvent.addHeat(heatOf(first));
        secondEvent.addHeat(heat());
        firstDay.addEvent(firstEvent);
        secondDay.addEvent(secondEvent);
        competition.addDay(firstDay);
        competition.addDay(secondDay);

        var details = view.details(competition);

        assertThat(details).isEqualTo(
                Icon.DURATION + " Тривалість днів: *2*\n"
                        + Icon.TEAM + " Кількість учасників: *2*\n"
                        + Icon.MEDAL + " Кількість змагань: *2*\n"
                        + Icon.START + " Кількість стартів: *3*\n");
    }

    @Test
    void detailsOfCompetitionWithoutDaysAreZero() {
        var details = view.details(placedCompetition(1));

        assertThat(details).isEqualTo(
                Icon.DURATION + " Тривалість днів: *0*\n"
                        + Icon.TEAM + " Кількість учасників: *0*\n"
                        + Icon.MEDAL + " Кількість змагань: *0*\n"
                        + Icon.START + " Кількість стартів: *0*\n");
    }

    @Test
    void competitionsInfoShowsTotalsAndYearRange() {
        var info = view.getCompetitionsInfo(10, 4, new YearRange("2020", "2023"));

        assertThat(info).isEqualTo(
                Icon.COMPETITION + "Всього змагань в базі: *10*\n"
                        + Icon.CALENDAR + "Дата : з *2020* по *2023* роки\n"
                        + Icon.RESULT + "Змагань, по яким заповнена інформація: *4*\n");
    }

    @Test
    void pageTextNumbersCompetitionsAndShowsPagePosition() {
        var page = new PageImpl<>(List.of(placedCompetition(1), placedCompetition(2)), PageRequest.of(1, 2), 6);

        var text = view.getTextForCompetitionsPage(page, CompetitionFilter.NONE);

        assertThat(text)
                .startsWith(Icon.CHAMPIONSHIP + "*Список змагань:*\n\n*" + Icon.getIconForNumber(1) + " *" + "_Cup_")
                .contains("*" + Icon.getIconForNumber(2) + " *_Cup_")
                .contains("Знайдено: *6*\n")
                .endsWith(Icon.PAGE_WITH_CURL + " Сторінка (*2*) з *3*     _[оберіть змагання за його номером]_");
    }

    @Test
    void pageTextOfEmptyPageSaysListIsEmpty() {
        var page = new PageImpl<CompetitionEntity>(List.of(), PageRequest.of(0, 5), 0);

        assertThat(view.getTextForCompetitionsPage(page, CompetitionFilter.NONE)).contains("Список пустий");
    }

    @Test
    void listWithNumbersSeparatesCompetitionsWithoutTrailingLineBreak() {
        var one = placedCompetition(1);
        var two = placedCompetition(2);

        var text = view.listWithNumbers(List.of(one, two));

        assertThat(text).isEqualTo(
                Icon.getIconicNumber(1) + " " + view.info(one) + "\n" + Icon.getIconicNumber(2) + " " + view.info(two));
    }

    @Test
    @DisplayName("middle page: both navigation buttons, one number button per competition")
    void keyboardOfMiddlePageHasBothNavigationButtons() {
        var page = new PageImpl<>(List.of(placedCompetition(11), placedCompetition(12)), PageRequest.of(1, 2), 6);

        var rows = view.getKeyboardForCompetitionsPage(page, CompetitionFilter.NONE).getKeyboard();

        assertThat(rows).hasSize(7);
        assertThat(texts(rows.get(0))).containsExactly(Icon.PREVIOUS + " Свіжіші", "Старіші " + Icon.NEXT);
        assertThat(callbacks(rows.get(0))).containsExactly(
                CommandCompetitions.getCallbackCommand(0), CommandCompetitions.getCallbackCommand(2));
        assertThat(texts(rows.get(1))).containsExactly(
                Icon.getIconForNumber(1).toString(), Icon.getIconForNumber(2).toString());
        assertThat(callbacks(rows.get(1))).containsExactly(
                CommandCompetition.getCallbackCommand(11), CommandCompetition.getCallbackCommand(12));
    }

    @Test
    void keyboardOfFirstPageHasOnlyOlderButton() {
        var page = new PageImpl<>(List.of(placedCompetition(1)), PageRequest.of(0, 1), 3);

        var rows = view.getKeyboardForCompetitionsPage(page, CompetitionFilter.NONE).getKeyboard();

        assertThat(callbacks(rows.get(0))).containsExactly(CommandCompetitions.getCallbackCommand(1));
    }

    @Test
    void keyboardOfLastPageHasOnlyNewerButton() {
        var page = new PageImpl<>(List.of(placedCompetition(1)), PageRequest.of(2, 1), 3);

        var rows = view.getKeyboardForCompetitionsPage(page, CompetitionFilter.NONE).getKeyboard();

        assertThat(callbacks(rows.get(0))).containsExactly(CommandCompetitions.getCallbackCommand(1));
        assertThat(texts(rows.get(0))).containsExactly(Icon.PREVIOUS + " Свіжіші");
    }

    @Test
    void keyboardOfSinglePageHasNoNavigationButtons() {
        var page = new PageImpl<>(List.of(placedCompetition(1)), PageRequest.of(0, 5), 1);

        var rows = view.getKeyboardForCompetitionsPage(page, CompetitionFilter.NONE).getKeyboard();

        assertThat(rows.get(0)).extracting(InlineKeyboardButton::getText)
                .containsExactly(Icon.getIconForNumber(1).toString());
    }

    @Test
    void emptyFilteredPageSaysNothingFoundAndKeepsFilterButtons() {
        var page = new PageImpl<CompetitionEntity>(List.of(), PageRequest.of(0, 3), 0);
        var filter = new CompetitionFilter("Київ", 0, 0, FilledMode.ALL);

        var text = view.getTextForCompetitionsPage(page, filter);
        var rows = view.getKeyboardForCompetitionsPage(page, filter).getKeyboard();

        assertThat(text).contains("За цими фільтрами змагань немає").doesNotContain("Сторінка");
        assertThat(rows).hasSize(4);
        assertThat(rows.stream().flatMap(List::stream).map(InlineKeyboardButton::getCallbackData))
                .doesNotContain(CommandCompetitions.getCallbackCommand(CompetitionListAction.TODAY));
        assertThat(callbacks(rows.get(0))).contains(CommandCompetitions.getCallbackCommand(CompetitionListAction.CITY_NEXT));
    }

    @Test
    @DisplayName("one page: nothing to jump to, so neither page nor jump buttons are shown")
    void singlePageHasNoNavigationRows() {
        var page = new PageImpl<>(List.of(placedCompetition(1)), PageRequest.of(0, 3), 1);

        var rows = view.getKeyboardForCompetitionsPage(page, CompetitionFilter.NONE).getKeyboard();

        assertThat(rows).hasSize(5);
        assertThat(texts(rows.get(0))).containsExactly(Icon.getIconForNumber(1).toString());
        assertThat(rows.stream().flatMap(List::stream).map(InlineKeyboardButton::getCallbackData))
                .doesNotContain(CommandCompetitions.getCallbackCommand(CompetitionListAction.TODAY));
    }

    @Test
    void pageTextShowsOnlyTheFiltersThatAreSet() {
        var page = new PageImpl<>(List.of(placedCompetition(1)), PageRequest.of(0, 3), 1);
        var filter = new CompetitionFilter("Київ", 5, 2024, FilledMode.FILLED);

        var text = view.getTextForCompetitionsPage(page, filter);

        assertThat(text).contains(Icon.FIND + " _Місто: Київ · Місяць: Травень · Рік: 2024 · Заповнені_\n");
        assertThat(view.getTextForCompetitionsPage(page, CompetitionFilter.NONE)).doesNotContain("Місто:");
    }

    @ParameterizedTest
    @CsvSource({"5,0,Місяць: Травень", "0,2024,Рік: 2024"})
    void pageTextShowsAFilterWithoutACity(int month, int year, String expected) {
        var page = new PageImpl<>(List.of(placedCompetition(1)), PageRequest.of(0, 3), 1);

        var text = view.getTextForCompetitionsPage(page, new CompetitionFilter(null, month, year, FilledMode.ALL));

        assertThat(text).contains(Icon.FIND + " _" + expected).doesNotContain("Місто:");
    }

    @Test
    @DisplayName("filter rows rotate in both directions, the middle button works as the right one")
    void keyboardHasFilterRowsWithRotationCallbacks() {
        var page = new PageImpl<>(List.of(placedCompetition(1)), PageRequest.of(0, 3), 1);
        var filter = new CompetitionFilter("Київ", 5, 2024, FilledMode.NOT_FILLED);

        var rows = view.getKeyboardForCompetitionsPage(page, filter).getKeyboard();

        assertThat(texts(rows.get(1))).containsExactly(Icon.PREVIOUS.toString(), "Місто: Київ", Icon.NEXT.toString());
        assertThat(callbacks(rows.get(1))).containsExactly(
                CommandCompetitions.getCallbackCommand(CompetitionListAction.CITY_PREVIOUS),
                CommandCompetitions.getCallbackCommand(CompetitionListAction.CITY_NEXT),
                CommandCompetitions.getCallbackCommand(CompetitionListAction.CITY_NEXT));
        assertThat(texts(rows.get(2))).containsExactly(Icon.PREVIOUS.toString(), "Місяць: Травень", Icon.NEXT.toString());
        assertThat(callbacks(rows.get(2))).containsExactly(
                CommandCompetitions.getCallbackCommand(CompetitionListAction.MONTH_PREVIOUS),
                CommandCompetitions.getCallbackCommand(CompetitionListAction.MONTH_NEXT),
                CommandCompetitions.getCallbackCommand(CompetitionListAction.MONTH_NEXT));
        assertThat(texts(rows.get(3))).containsExactly(Icon.PREVIOUS.toString(), "Рік: 2024", Icon.NEXT.toString());
        assertThat(callbacks(rows.get(3))).containsExactly(
                CommandCompetitions.getCallbackCommand(CompetitionListAction.YEAR_PREVIOUS),
                CommandCompetitions.getCallbackCommand(CompetitionListAction.YEAR_NEXT),
                CommandCompetitions.getCallbackCommand(CompetitionListAction.YEAR_NEXT));
        assertThat(texts(rows.get(4))).containsExactly("Змагання: Незаповнені");
        assertThat(callbacks(rows.get(4))).containsExactly(CommandCompetitions.getCallbackCommand(CompetitionListAction.FILLED_NEXT));
    }

    @Test
    void jumpRowOffersFirstTodayAndLastPageOnlyWhereTheyMakeSense() {
        var middle = new PageImpl<>(List.of(placedCompetition(1)), PageRequest.of(1, 1), 3);
        var first = new PageImpl<>(List.of(placedCompetition(1)), PageRequest.of(0, 1), 3);

        var middleRow = view.getKeyboardForCompetitionsPage(middle, CompetitionFilter.NONE).getKeyboard().get(2);
        var firstRow = view.getKeyboardForCompetitionsPage(first, CompetitionFilter.NONE).getKeyboard().get(2);

        assertThat(texts(middleRow)).containsExactly("⏮ Майбутнє", "Сьогодні", "Минуле ⏭");
        assertThat(callbacks(middleRow)).containsExactly(
                CommandCompetitions.getCallbackCommand(0),
                CommandCompetitions.getCallbackCommand(CompetitionListAction.TODAY),
                CommandCompetitions.getCallbackCommand(2));
        assertThat(callbacks(firstRow)).containsExactly(
                CommandCompetitions.getCallbackCommand(CompetitionListAction.TODAY),
                CommandCompetitions.getCallbackCommand(2));
    }

    @Test
    void competitionsKeyboardOpensTheList() {
        var rows = view.getCompetitionsKeyboard().getKeyboard();

        assertThat(rows).hasSize(1);
        assertThat(texts(rows.get(0))).containsExactly(Icon.COMPETITION + " Переглянути змагання");
        assertThat(callbacks(rows.get(0))).containsExactly(CommandCompetitions.getCallbackCommand());
    }

    @Test
    void backKeyboardReturnsToTheCompetition() {
        var rows = view.getBackToCompetitionKeyboard(placedCompetition(7)).getKeyboard();

        assertThat(callbacks(rows.get(0))).containsExactly(CommandCompetition.getCallbackCommand(7));
    }

    @Test
    void participantButtonOpensHisHeatLinesInTheCompetition() {
        var button = view.participantInCompetitionButton("Kolya", placedCompetition(7), participant(3));

        assertThat(button.getText()).isEqualTo("Kolya");
        assertThat(button.getCallbackData())
                .isEqualTo(CommandShowHeatLinesInCompetitionForParticipant.getCallbackCommand(3, 7));
    }
}
