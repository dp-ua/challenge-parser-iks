package com.dp_ua.iksparser.bot.abilities.infoview;

import com.dp_ua.iksparser.bot.Icon;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionListAction;
import com.dp_ua.iksparser.bot.command.impl.competition.CommandCompetition;
import com.dp_ua.iksparser.bot.command.impl.competition.CommandCompetitions;
import com.dp_ua.iksparser.bot.command.impl.participants.CommandShowHeatLinesInCompetitionForParticipant;
import com.dp_ua.iksparser.dba.dto.CompetitionFilter;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.CompetitionStatus;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.service.YearRange;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.dp_ua.iksparser.bot.Icon.*;
import static com.dp_ua.iksparser.service.MessageCreator.*;

@Component
public class CompetitionView {

    private static final String ANY = "Всі";
    private static final String CITY_LABEL = "Місто: ";
    private static final String MONTH_LABEL = "Місяць: ";
    private static final String YEAR_LABEL = "Рік: ";
    private static final String FILLED_LABEL = "Змагання: ";
    private static final String FIRST_PAGE = "⏮ Майбутнє";
    private static final String LAST_PAGE = "Минуле ⏭";
    private static final String TODAY_BUTTON = "Сьогодні";
    private static final List<String> MONTH_NAMES = List.of("Січень", "Лютий", "Березень", "Квітень", "Травень", "Червень",
            "Липень", "Серпень", "Вересень", "Жовтень", "Листопад", "Грудень");

    public String getTextForCompetitionsPage(Page<CompetitionEntity> page, CompetitionFilter filter) {
        var competitions = page.getContent();
        var result = new StringBuilder();
        result
                .append(CHAMPIONSHIP)
                .append(BOLD)
                .append("Список змагань:")
                .append(BOLD)
                .append(END_LINE);
        if (!filter.isEmpty()) {
            result
                    .append(FIND)
                    .append(SPACE)
                    .append(ITALIC)
                    .append(filterDescription(filter))
                    .append(ITALIC)
                    .append(END_LINE);
        }
        result.append(END_LINE);

        result.append(
                IntStream.range(0, competitions.size())
                        .mapToObj(i -> {
                            int count = i + 1;
                            var sb = new StringBuilder();
                            sb.append(BOLD)
                                    .append(Icon.getIconForNumber(count))
                                    .append(" ")
                                    .append(BOLD); // number
                            var competition = competitions.get(i);
                            sb
                                    .append(info(competition))
                                    .append(END_LINE);

                            return sb.toString();
                        })
                        .reduce((s1, s2) -> s1 + END_LINE + s2)
                        .orElse(filter.isEmpty() ? "Список пустий" : "За цими фільтрами змагань немає")
        );

        result.append(END_LINE)
                .append(END_LINE);
        if (competitions.isEmpty()) {
            return result.toString();
        }
        result
                .append("Знайдено: ")
                .append(BOLD)
                .append(page.getTotalElements())
                .append(BOLD)
                .append(END_LINE)
                .append(PAGE_WITH_CURL)
                .append(" Сторінка ")
                .append("(")
                .append(BOLD)
                .append(page.getNumber() + 1)
                .append(BOLD)
                .append(")")
                .append(" з ")
                .append(BOLD)
                .append(page.getTotalPages())
                .append(BOLD);

        result
                .append("     ")
                .append(ITALIC)
                .append("[оберіть змагання за його номером]")
                .append(ITALIC);

        return result.toString();
    }

    public String listWithNumbers(List<CompetitionEntity> competitions) {
        var sb = new StringBuilder();
        for (int i = 0; i < competitions.size(); i++) {
            var competition = competitions.get(i);
            sb
                    .append(Icon.getIconicNumber(i + 1))
                    .append(SPACE)
                    .append(info(competition));
            if (i < competitions.size() - 1) {
                sb.append(END_LINE);
            }
        }
        return sb.toString();
    }

    public InlineKeyboardMarkup getKeyboardForCompetitionsPage(Page<CompetitionEntity> page, CompetitionFilter filter) {
        var competitions = page.getContent();
        var rows = new ArrayList<List<InlineKeyboardButton>>();

        addIfNotEmpty(rows, getRowWithPages(page));

        var numbers = new ArrayList<InlineKeyboardButton>();
        IntStream.range(0, competitions.size()).forEach(i -> {
            var competition = competitions.get(i);
            int count = i + 1;
            var button = SERVICE.getKeyboardButton(
                    Icon.getIconForNumber(count).toString(),
                    CommandCompetition.getCallbackCommand(competition.getId())
            );
            numbers.add(button);
        });
        addIfNotEmpty(rows, numbers);

        addIfNotEmpty(rows, getRowWithJumps(page));
        rows.add(getFilterRow(CITY_LABEL + cityName(filter), CompetitionListAction.CITY_PREVIOUS, CompetitionListAction.CITY_NEXT));
        rows.add(getFilterRow(MONTH_LABEL + monthName(filter.month()), CompetitionListAction.MONTH_PREVIOUS, CompetitionListAction.MONTH_NEXT));
        rows.add(getFilterRow(YEAR_LABEL + yearName(filter.year()), CompetitionListAction.YEAR_PREVIOUS, CompetitionListAction.YEAR_NEXT));
        rows.add(List.of(SERVICE.getKeyboardButton(
                FILLED_LABEL + filledName(filter.filled()),
                CommandCompetitions.getCallbackCommand(CompetitionListAction.FILLED_NEXT))));

        return SERVICE.getKeyboard(rows);
    }

    private static void addIfNotEmpty(List<List<InlineKeyboardButton>> rows, List<InlineKeyboardButton> row) {
        if (!row.isEmpty()) {
            rows.add(row);
        }
    }

    private List<InlineKeyboardButton> getRowWithJumps(Page<CompetitionEntity> page) {
        var row = new ArrayList<InlineKeyboardButton>();
        int number = page.getNumber();
        int totalPages = page.getTotalPages();
        // with one page (or none) no jump leads anywhere
        if (totalPages <= 1) {
            return row;
        }
        if (number > 0) {
            row.add(SERVICE.getKeyboardButton(FIRST_PAGE, CommandCompetitions.getCallbackCommand(0)));
        }
        row.add(SERVICE.getKeyboardButton(TODAY_BUTTON, CommandCompetitions.getCallbackCommand(CompetitionListAction.TODAY)));
        if (number < totalPages - 1) {
            row.add(SERVICE.getKeyboardButton(LAST_PAGE, CommandCompetitions.getCallbackCommand(totalPages - 1)));
        }
        return row;
    }

    private List<InlineKeyboardButton> getFilterRow(String label, CompetitionListAction previous, CompetitionListAction next) {
        return List.of(
                SERVICE.getKeyboardButton(PREVIOUS.toString(), CommandCompetitions.getCallbackCommand(previous)),
                SERVICE.getKeyboardButton(label, CommandCompetitions.getCallbackCommand(next)),
                SERVICE.getKeyboardButton(NEXT.toString(), CommandCompetitions.getCallbackCommand(next)));
    }

    private String filterDescription(CompetitionFilter filter) {
        var parts = new ArrayList<String>();
        if (StringUtils.isNotEmpty(filter.city())) {
            parts.add(CITY_LABEL + filter.city());
        }
        if (filter.month() > 0) {
            parts.add(MONTH_LABEL + monthName(filter.month()));
        }
        if (filter.year() > 0) {
            parts.add(YEAR_LABEL + filter.year());
        }
        if (filter.filled() != CompetitionFilter.FilledMode.ALL) {
            parts.add(filledName(filter.filled()));
        }
        return String.join(" · ", parts);
    }

    private String cityName(CompetitionFilter filter) {
        return StringUtils.isEmpty(filter.city()) ? ANY : filter.city();
    }

    private String monthName(int month) {
        return month == 0 ? ANY : MONTH_NAMES.get(month - 1);
    }

    private String yearName(int year) {
        return year == 0 ? ANY : String.valueOf(year);
    }

    private String filledName(CompetitionFilter.FilledMode mode) {
        return switch (mode) {
            case ALL -> ANY;
            case FILLED -> "Заповнені";
            case NOT_FILLED -> "Незаповнені";
        };
    }

    private List<InlineKeyboardButton> getRowWithPages(Page<CompetitionEntity> page) {
        var row = new ArrayList<InlineKeyboardButton>();

        int number = page.getNumber();
        int totalPages = page.getTotalPages();
        if (number > 0) {
            var leftPage = SERVICE.getKeyboardButton(
                    PREVIOUS + " Свіжіші",
                    CommandCompetitions.getCallbackCommand(number - 1)
            );
            row.add(leftPage);
        }
        if (number < totalPages - 1) {
            var rightPage = SERVICE.getKeyboardButton(
                    "Старіші " + NEXT,
                    CommandCompetitions.getCallbackCommand(number + 1)
            );
            row.add(rightPage);
        }
        return row;
    }

    public String info(CompetitionEntity competition) {
        return new StringBuilder()
                .append(name(competition))
                .append(END_LINE)
                .append(date(competition))
                .append(END_LINE)
                .append(area(competition))
                .append(SPACE)
                .append(link(competition))
                .append(END_LINE)
                .toString();
    }

    public String notFilledInfo() {
        return new StringBuilder()
                .append(WARNING)
                .append(SPACE)
                .append(END_LINE)
                .append("Детальна інформація про змагання відсутня")
                .append(SPACE)
                .append(WARNING)
                .append(END_LINE)
                .toString();
    }

    public String name(CompetitionEntity competition) {
        return ITALIC +
                competition.getName() +
                ITALIC;
    }

    public String date(CompetitionEntity competition) {
        var sb = new StringBuilder();
        sb
                .append(SPACE)
                .append(SPACE)
                .append(CALENDAR)
                .append(ITALIC)
                .append(" Дата: ")
                .append(ITALIC)
                .append(competition.getBeginDate())
                .append(" - ")
                .append(competition.getEndDate());

        icon(competition).ifPresent(icon ->
                sb
                        .append(" ")
                        .append(icon)
        );

        return sb.toString();
    }

    public String nameAndDate(CompetitionEntity competition) {
        return name(competition) +
                END_LINE +
                date(competition);
    }

    public String area(CompetitionEntity competition) {
        return SPACE +
                SPACE +
                AREA +
                ITALIC +
                " Місце проведення: " +
                ITALIC +
                competition.getCountry() +
                ", " +
                BOLD +
                competition.getCity() +
                BOLD;
    }

    public String link(CompetitionEntity competition) {
        var sb = new StringBuilder();
        if (competition.getUrl().isEmpty()) return sb.toString();
        sb
                .append(SPACE)
                .append(LINK)
                .append("посилання")
                .append(Icon.URL)
                .append(LINK_END)
                .append(LINK_SEPARATOR)
                .append(competition.getUrl())
                .append(LINK_SEPARATOR_END);
        return sb.toString();
    }

    public Optional<Icon> icon(CompetitionEntity competition) {
        return CompetitionStatus.getByName(competition.getStatus())
                .map(status -> switch (status) {
                    case C_CANCELED -> GRAY_CIRCLE;
                    case C_PLANED -> BLUE_CIRCLE;
                    case C_NOT_STARTED -> GREEN_CIRCLE;
                    case C_IN_PROGRESS -> RED_CIRCLE;
                    case C_FINISHED -> LIGHT_GRAY_CIRCLE;
                });
    }

    public String details(CompetitionEntity competition) {
        var sb = new StringBuilder();
        sb
                .append(DURATION)
                .append(" Тривалість днів: ")
                .append(BOLD)
                .append(competition.getDays().size())
                .append(BOLD)
                .append(END_LINE);

        int participantsCount = competition.getDays().stream()
                .flatMap(day -> day.getEvents().stream())
                .flatMap(event -> event.getHeats().stream())
                .flatMap(heap -> heap.getHeatLines().stream())
                .map(HeatLineEntity::getParticipant)
                .collect(Collectors.toSet()).size();
        sb
                .append(TEAM)
                .append(" Кількість учасників: ")
                .append(BOLD)
                .append(participantsCount)
                .append(BOLD)
                .append(END_LINE);

        int eventCount = competition.getDays().stream()
                .flatMap(day -> day.getEvents().stream())
                .collect(Collectors.toSet()).size();
        sb
                .append(MEDAL)
                .append(" Кількість змагань: ")
                .append(BOLD)
                .append(eventCount)
                .append(BOLD)
                .append(END_LINE);

        int heatCount = competition.getDays().stream()
                .flatMap(day -> day.getEvents().stream())
                .flatMap(event -> event.getHeats().stream())
                .collect(Collectors.toSet()).size();
        sb
                .append(START)
                .append(" Кількість стартів: ")
                .append(BOLD)
                .append(heatCount)
                .append(BOLD)
                .append(END_LINE);
        return sb.toString();
    }

    public InlineKeyboardMarkup getCompetitionsKeyboard() {
        return SERVICE.getKeyboard(getCompetitionsButtons());
    }

    private List<List<InlineKeyboardButton>> getCompetitionsButtons() {
        var rows = new ArrayList<List<InlineKeyboardButton>>();
        var row = new ArrayList<InlineKeyboardButton>();

        var button = SERVICE.getKeyboardButton(
                COMPETITION + " Переглянути змагання",
                CommandCompetitions.getCallbackCommand());
        row.add(button);
        rows.add(row);
        return rows;
    }

    public String getCompetitionsInfo(long allCompetitions, long filledCompetitions, YearRange years) {
        var sb = new StringBuilder();
        sb
                .append(COMPETITION)
                .append("Всього змагань в базі: ")
                .append(BOLD)
                .append(allCompetitions)
                .append(BOLD)
                .append(END_LINE)
                .append(CALENDAR)
                .append("Дата : з ")
                .append(BOLD)
                .append(years.getMinYear())
                .append(BOLD)
                .append(" по ")
                .append(BOLD)
                .append(years.getMaxYear())
                .append(BOLD)
                .append(" роки")
                .append(END_LINE)
                .append(RESULT)
                .append("Змагань, по яким заповнена інформація: ")
                .append(BOLD)
                .append(filledCompetitions)
                .append(BOLD)
                .append(END_LINE);
        return sb.toString();
    }

    public InlineKeyboardMarkup getBackToCompetitionKeyboard(CompetitionEntity competition) {
        var rows = new ArrayList<List<InlineKeyboardButton>>();

        var row = SERVICE.getBackButton(
                CommandCompetition.getCallbackCommand(competition.getId())
        );
        rows.add(row);

        return SERVICE.getKeyboard(rows);
    }

    public InlineKeyboardButton participantInCompetitionButton(String buttonText, CompetitionEntity competition, ParticipantEntity participant) {
        return SERVICE.getKeyboardButton(
                buttonText,
                CommandShowHeatLinesInCompetitionForParticipant.getCallbackCommand(participant.getId(), competition.getId())
        );
    }
}
