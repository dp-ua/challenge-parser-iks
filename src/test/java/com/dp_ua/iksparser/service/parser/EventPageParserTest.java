package com.dp_ua.iksparser.service.parser;

import com.dp_ua.iksparser.dba.entity.CoachEntity;
import com.dp_ua.iksparser.dba.entity.HeatEntity;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.service.CoachService;
import com.dp_ua.iksparser.dba.service.HeatLineService;
import com.dp_ua.iksparser.dba.service.HeatService;
import com.dp_ua.iksparser.dba.service.ParticipantService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.dp_ua.iksparser.testdata.CoachTestUtils.coach;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventPageParserTest {

    private static final String PROFILE_URL = "https://example.com/participant/1";
    private static final String SECOND_PROFILE_URL = "https://example.com/participant/2";

    @Mock
    private HeatService heatService;
    @Mock
    private ParticipantService participantService;
    @Mock
    private CoachService coachService;
    @Mock
    private HeatLineService heatLineService;
    @Mock
    private ServiceParser serviceParser;

    @InjectMocks
    private EventPageParser eventPageParser;

    @BeforeEach
    void setUp() {
        lenient().when(serviceParser.cleanTextFromEmoji(anyString()))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    /** A row of the site table: lane, bib, two empty cells, profile link, surname, name, born, region, team, coaches. */
    private static String row(String lane, String bib, String url, String surname, String name, String born,
                              String region, String team, String coaches) {
        return "<tr><td>" + lane + "</td><td>" + bib + "</td><td></td><td></td>"
                + "<td><a href='" + url + "'>Профиль</a></td>"
                + "<td><span>" + surname + "</span></td><td><span>" + name + "</span></td>"
                + "<td>" + born + "</td><td>" + region + "</td><td>" + team + "</td><td>" + coaches + "</td></tr>";
    }

    private static String petrenkoRow(String coaches) {
        return row("1", "123", PROFILE_URL, "Петренко", "Іван", "2000", "Київ", "ДЮСШ №1", coaches);
    }

    private static Document page(String... tables) {
        var body = new StringBuilder();
        for (var table : tables) {
            body.append("<div class='table-responsive'><table class='table'>").append(table).append("</table></div>");
        }
        return Jsoup.parse("<html><body>" + body + "</body></html>");
    }

    private static List<String> coachNames(HeatLineEntity heatLine) {
        return heatLine.getCoaches().stream().map(CoachEntity::getName).toList();
    }

    @Test
    void everyTableBecomesAHeatWithItsLinesParticipantsAndCoaches() {
        var document = page(
                petrenkoRow("Сидоренко В.А., Іваненко А.Б.")
                        + row("2", "456", SECOND_PROFILE_URL, "Коваленко", "Олег", "2001", "Львів", "СДЮШОР",
                        "Петров С.С."),
                row("1", "789", "https://example.com/participant/3", "Шевченко", "Микола", "1999", "Одеса",
                        "СК Олімп", "Левченко О.В."));

        var heats = eventPageParser.getHeats(document);

        assertThat(heats).extracting(HeatEntity::getName).containsExactly("Забіг 0", "Забіг 1");
        var firstHeatLines = heats.get(0).getHeatLines();
        assertThat(firstHeatLines).extracting(HeatLineEntity::getLane, HeatLineEntity::getBib)
                .containsExactly(tuple("1", "123"), tuple("2", "456"));
        assertThat(firstHeatLines).extracting(HeatLineEntity::getParticipant).containsExactly(
                participant("Іван", "Петренко", "2000", "Київ", "ДЮСШ №1", PROFILE_URL),
                participant("Олег", "Коваленко", "2001", "Львів", "СДЮШОР", SECOND_PROFILE_URL));
        assertThat(coachNames(firstHeatLines.get(0))).containsExactly("Сидоренко В.А.", "Іваненко А.Б.");
        assertThat(coachNames(firstHeatLines.get(1))).containsExactly("Петров С.С.");
        assertThat(heats.get(1).getHeatLines()).hasSize(1);
    }

    @Test
    void linksBetweenHeatLineHeatAndParticipantAreSetInBothDirections() {
        var heats = eventPageParser.getHeats(page(petrenkoRow("Сидоренко В.А.")));

        var heatLine = heats.get(0).getHeatLines().get(0);
        assertThat(heatLine.getHeat()).isSameAs(heats.get(0));
        assertThat(heatLine.getParticipant().getHeatLines()).containsExactly(heatLine);
        assertThat(heatLine.getCoaches().get(0).getHeatLines()).containsExactly(heatLine);
    }

    @Test
    void tableWithoutParticipantRowsGivesNoHeatAndTheCreatedHeatIsDeleted() {
        var heats = eventPageParser.getHeats(page("<tr><td colspan='11'>Нет участников</td></tr>"));

        assertThat(heats).isEmpty();
        verify(heatService).delete(any(HeatEntity.class));
    }

    @Test
    void knownParticipantIsReusedNotCreated() {
        var known = participant("Іван", "Петренко", "2000", "Київ", "ДЮСШ №1", "https://example.com/existing");
        when(participantService.findParticipant("Петренко", "Іван", "2000")).thenReturn(known);

        var heats = eventPageParser.getHeats(page(petrenkoRow("")));

        var heatLine = heats.get(0).getHeatLines().get(0);
        assertThat(heatLine.getParticipant()).isSameAs(known);
        assertThat(known.getUrl()).isEqualTo("https://example.com/existing");
    }

    @Test
    void knownParticipantWithoutUrlGetsTheUrlFromThePageAndIsSaved() {
        var known = participant("Іван", "Петренко", "2000", "Київ", "ДЮСШ №1", "");
        when(participantService.findParticipant("Петренко", "Іван", "2000")).thenReturn(known);

        eventPageParser.getHeats(page(petrenkoRow("")));

        assertThat(known.getUrl()).isEqualTo(PROFILE_URL);
        verify(participantService, atLeastOnce()).save(known);
    }

    @Test
    void knownCoachIsReusedAndOthersAreCreated() {
        var known = coach("Сидоренко В.А.");
        when(coachService.findByName("Сидоренко В.А.")).thenReturn(known);

        var heats = eventPageParser.getHeats(page(petrenkoRow("Сидоренко В.А., Іваненко А.Б.")));

        var coaches = heats.get(0).getHeatLines().get(0).getCoaches();
        assertThat(coaches).containsExactly(known, coach("Іваненко А.Б."));
        assertThat(coaches.get(0)).isSameAs(known);
    }

    @Test
    void emptyCoachCellGivesNoCoaches() {
        var heats = eventPageParser.getHeats(page(petrenkoRow("")));

        assertThat(heats.get(0).getHeatLines().get(0).getCoaches()).isEmpty();
        verify(coachService, never()).save(any(CoachEntity.class));
    }

    @Test
    void emojiAreCleanedFromSurnameAndName() {
        when(serviceParser.cleanTextFromEmoji("Петренко🏆")).thenReturn("Петренко");

        var heats = eventPageParser.getHeats(page(
                row("1", "123", PROFILE_URL, "Петренко🏆", "Іван", "2000", "Київ", "ДЮСШ №1", "")));

        assertThat(heats.get(0).getHeatLines().get(0).getParticipant())
                .isEqualTo(participant("Іван", "Петренко", "2000", "Київ", "ДЮСШ №1", PROFILE_URL));
    }
}
