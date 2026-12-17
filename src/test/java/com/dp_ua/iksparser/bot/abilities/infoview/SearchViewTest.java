package com.dp_ua.iksparser.bot.abilities.infoview;

import com.dp_ua.iksparser.bot.Icon;
import com.dp_ua.iksparser.dba.entity.CoachEntity;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatLine;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchViewTest {

    private static final String COMPETITION_INFO = "[competition info]";
    private static final String COMPETITION_NAME_AND_DATE = "[name and date]";
    private static final String PARTICIPANT_INFO = "[participant info]";
    private static final String IN_COMPETITION = Icon.FIND
            + "Пошук участі спортсмена буде проводитись в івенті: \n" + COMPETITION_INFO;

    @Mock
    private CompetitionView competitionView;
    @Mock
    private ParticipantView participantView;
    @Mock
    private HeatLineView heatLineView;

    private SearchView view;

    @BeforeEach
    void setUp() {
        view = new SearchView(competitionView, participantView, heatLineView);
    }

    @Test
    void searchByBibAsksForTheNumberAndNamesTheCompetition() {
        var competition = competition(1);
        when(competitionView.info(competition)).thenReturn(COMPETITION_INFO);

        assertThat(view.findByBibNumber(competition)).isEqualTo(
                "Напишіть в чат нагрудний номер спортсмена, якого хочете знайти" + Icon.LOOK
                        + "\n\n" + IN_COMPETITION);
    }

    @Test
    void searchByNameAsksForSurnamePartAndNamesTheCompetition() {
        var competition = competition(1);
        when(competitionView.info(competition)).thenReturn(COMPETITION_INFO);

        assertThat(view.findByName(competition)).isEqualTo(
                "Напишіть в чат прізвище спортсмена(або частину), якого шукаєте" + Icon.LOOK
                        + "\n\n" + IN_COMPETITION);
    }

    @Test
    void searchByCoachAsksForSurnamePartAndNamesTheCompetition() {
        var competition = competition(1);
        when(competitionView.info(competition)).thenReturn(COMPETITION_INFO);

        assertThat(view.findByCoach(competition)).isEqualTo(
                Icon.LOOK + "Напишіть в чат прізвище тренера(або частину), якого шукаєте"
                        + "\n\n" + IN_COMPETITION);
    }

    @Test
    void coachHeaderWithAthletesAnnouncesThem() {
        var competition = competition(1);
        var coach = new CoachEntity();
        coach.setName("Coach Name");
        when(competitionView.nameAndDate(competition)).thenReturn(COMPETITION_NAME_AND_DATE);

        var header = view.foundParticipantHeader(coach, List.of(heatLine(participant(), 1)), competition);

        assertThat(header).isEqualTo(
                Icon.LOOK + "*Знайдено тренера: *\n"
                        + Icon.COACH + "*Coach Name*\n\n"
                        + "*В змаганні: *" + COMPETITION_NAME_AND_DATE + "\n\n"
                        + "_Заявлені такі спортсмени: _\n\n");
    }

    @Test
    void coachHeaderWithoutAthletesSaysCoachEnrolledNobody() {
        var competition = competition(1);
        var coach = new CoachEntity();
        coach.setName("Coach Name");
        when(competitionView.nameAndDate(competition)).thenReturn(COMPETITION_NAME_AND_DATE);

        var header = view.foundParticipantHeader(coach, List.of(), competition);

        assertThat(header).endsWith("_Тренер не заявив спортсменів_\n\n");
    }

    @Test
    void foundParticipantMessageListsHeatLinesAfterTheCompetition() {
        var competition = competition(1);
        var participant = participant();
        List<HeatLineEntity> heatLines = List.of(heatLine(participant, 1));
        when(participantView.info(participant)).thenReturn(PARTICIPANT_INFO);
        when(competitionView.nameAndDate(competition)).thenReturn(COMPETITION_NAME_AND_DATE);
        when(heatLineView.heatLinesListInfo(participant, heatLines)).thenReturn(List.of("[line 1]", "[line 2]"));

        var message = view.foundParticipantInCompetitionMessage(participant, competition, heatLines);

        assertThat(message).isEqualTo(
                Icon.LOOK + " *Спортсмен: *\n" + PARTICIPANT_INFO + "\n\n"
                        + COMPETITION_NAME_AND_DATE + "\n\n"
                        + Icon.HEAT + " Приймає участь у змаганнях: \n"
                        + "[line 1][line 2]");
    }
}
