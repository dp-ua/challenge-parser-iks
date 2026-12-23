package com.dp_ua.iksparser.bot.abilities.competition;

import static com.dp_ua.iksparser.bot.event.SendMessageEvent.MsgType.CHAT_ACTION;
import static com.dp_ua.iksparser.configuration.Constants.INPUT_BIB;
import static com.dp_ua.iksparser.configuration.Constants.INPUT_SURNAME;
import static com.dp_ua.iksparser.configuration.Constants.MAX_PARTICIPANTS_SIZE_TO_FIND;
import static com.dp_ua.iksparser.testdata.CompetitionTestUtils.competition;
import static com.dp_ua.iksparser.testdata.DayTestUtils.day;
import static com.dp_ua.iksparser.testdata.EventTestUtils.event;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heat;
import static com.dp_ua.iksparser.testdata.HeatTestUtils.heatLine;
import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import com.dp_ua.iksparser.bot.abilities.StateService;
import com.dp_ua.iksparser.bot.abilities.infoview.CompetitionView;
import com.dp_ua.iksparser.bot.abilities.infoview.HeatLineView;
import com.dp_ua.iksparser.bot.abilities.infoview.ParticipantView;
import com.dp_ua.iksparser.bot.abilities.infoview.SearchView;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContainer;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentFactory;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentGenerator;
import com.dp_ua.iksparser.bot.abilities.response.ResponseType;
import com.dp_ua.iksparser.bot.abilities.subscribe.SubscribeFacade;
import com.dp_ua.iksparser.bot.command.impl.CommandSearchByBibNumberWithBib;
import com.dp_ua.iksparser.bot.command.impl.CommandSearchByCoachWithName;
import com.dp_ua.iksparser.bot.command.impl.CommandSearchByNameWithName;
import com.dp_ua.iksparser.bot.command.impl.competition.CommandCompetitions;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import com.dp_ua.iksparser.dba.entity.CoachEntity;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionListAction;
import com.dp_ua.iksparser.bot.command.impl.competition.CommandCompetitions;
import com.dp_ua.iksparser.configuration.CompetitionProperties;
import com.dp_ua.iksparser.dba.dto.CompetitionDto;
import com.dp_ua.iksparser.dba.dto.CompetitionFilter;
import com.dp_ua.iksparser.dba.dto.CompetitionFilter.FilledMode;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.HeatLineEntity;
import com.dp_ua.iksparser.dba.service.CoachService;
import com.dp_ua.iksparser.dba.service.CompetitionCityRanking;
import com.dp_ua.iksparser.dba.service.CompetitionService;
import com.dp_ua.iksparser.dba.service.HeatLineService;
import com.dp_ua.iksparser.dba.service.ParticipantService;
import com.dp_ua.iksparser.service.JsonReader;
import com.dp_ua.iksparser.service.YearRange;
import com.dp_ua.iksparser.service.MessageCreator;
import com.dp_ua.iksparser.service.parser.MainParserService;

class CompetitionFacadeImplTest {

    private static final String CHAT_ID = "42";
    private static final int EDIT_MESSAGE_ID = 77;
    private static final long COMPETITION_ID = 5L;
    private static final String SCREEN_TEXT = "screen text";
    private static final int PAGE_SIZE = 4;
    private static final String KEEP_LIST = CommandCompetitions.getCallbackCommand(CompetitionListAction.KEEP);
    private static final String NOT_FOUND = "Змагання не знайдено";

    private CompetitionService competitionService;
    private HeatLineService heatLineService;
    private CoachService coachService;
    private ParticipantService participantService;
    private MainParserService mainParser;
    private SubscribeFacade subscribeFacade;
    private CompetitionView competitionView;
    private SearchView searchView;
    private ParticipantView participantView;
    private HeatLineView heatLineView;
    private ResponseContentGenerator generator;
    private ApplicationEventPublisher publisher;
    private StateService stateService;
    private CompetitionEntity competition;
    private InlineKeyboardMarkup backToCompetition;
    private CompetitionListStateHolder listStateHolder;
    private CompetitionCityRanking cityRanking;
    private CompetitionFacadeImpl facade;

    @BeforeEach
    void setUp() {
        competitionService = mock(CompetitionService.class);
        heatLineService = mock(HeatLineService.class);
        coachService = mock(CoachService.class);
        participantService = mock(ParticipantService.class);
        mainParser = mock(MainParserService.class);
        subscribeFacade = mock(SubscribeFacade.class);
        competitionView = mock(CompetitionView.class);
        searchView = mock(SearchView.class);
        participantView = mock(ParticipantView.class);
        heatLineView = mock(HeatLineView.class);
        publisher = mock(ApplicationEventPublisher.class);
        stateService = new StateService();

        competition = competition(COMPETITION_ID);
        when(competitionService.findById(COMPETITION_ID)).thenReturn(competition);
        backToCompetition = new InlineKeyboardMarkup(new ArrayList<>());
        when(competitionView.getBackToCompetitionKeyboard(competition)).thenReturn(backToCompetition);

        generator = mock(ResponseContentGenerator.class);
        var container = new ResponseContainer(SCREEN_TEXT, new InlineKeyboardMarkup(new ArrayList<>()));
        when(generator.getContainer(any(Object[].class))).thenReturn(container);
        var contentFactory = mock(ResponseContentFactory.class);
        when(contentFactory.getContentForResponse(any(ResponseType.class))).thenReturn(generator);

        when(competitionView.getTextForCompetitionsPage(any(), any())).thenReturn("list");
        listStateHolder = new CompetitionListStateHolder();
        cityRanking = mock(CompetitionCityRanking.class);
        var properties = new CompetitionProperties();
        properties.setMenuPageSize(PAGE_SIZE);
        facade = new CompetitionFacadeImpl(subscribeFacade, mainParser, competitionService, coachService,
                participantService, competitionView, heatLineView, participantView, searchView, heatLineService,
                properties, listStateHolder, cityRanking);
        ReflectionTestUtils.setField(facade, "publisher", publisher);
        ReflectionTestUtils.setField(facade, "stateService", stateService);
        ReflectionTestUtils.setField(facade, "contentFactory", contentFactory);
        ReflectionTestUtils.setField(facade, "jSonReader", new JsonReader());
    }

    private List<SendMessageEvent> sentMessages() {
        var captor = ArgumentCaptor.forClass(SendMessageEvent.class);
        verify(publisher, org.mockito.Mockito.atLeast(0)).publishEvent(captor.capture());
        return captor.getAllValues().stream().filter(event -> event.getMsgType() != CHAT_ACTION).toList();
    }

    private List<String> sentTexts() {
        return sentMessages().stream().map(CompetitionFacadeImplTest::textOf).toList();
    }

    private static String textOf(SendMessageEvent event) {
        return event.getMessage() instanceof SendMessage send ? send.getText()
                : ((EditMessageText) event.getMessage()).getText();
    }

    private static List<String> callbacksOf(InlineKeyboardMarkup keyboard) {
        return keyboard.getKeyboard().stream()
                .flatMap(List::stream)
                .map(InlineKeyboardButton::getCallbackData)
                .toList();
    }

    private static String nameRequest(long competitionId, String name) {
        return "{\"id\":\"" + competitionId + "\",\"name\":\"" + name + "\"}";
    }

    private static List<HeatLineEntity> linesOfParticipants(int count) {
        return LongStream.rangeClosed(1, count).mapToObj(id -> heatLine(participant("Name" + id, "Surname" + id), (int) id)).toList();
    }

    // ---- list of competitions

    private Page<CompetitionEntity> pageOf(int number) {
        return new PageImpl<>(List.of(competition), PageRequest.of(number, PAGE_SIZE), 100);
    }

    private void closestPageIs(CompetitionFilter filter, Page<CompetitionEntity> page) {
        when(competitionService.getPagedCompetitionsClosetToDate(any(), eq(PAGE_SIZE), eq(filter))).thenReturn(page);
    }

    private void stateIs(CompetitionFilter filter, int page) {
        listStateHolder.save(CHAT_ID, new CompetitionListState(filter, page), Instant.now());
    }

    private CompetitionListState rememberedState() {
        return listStateHolder.find(CHAT_ID, Instant.now()).orElseThrow();
    }

    @Test
    @DisplayName("entering the menu clears the filters and opens the competitions closest to today")
    void resetOpensClosestToDateWithoutFilters() {
        stateIs(new CompetitionFilter("Київ", 5, 0, FilledMode.FILLED), 4);
        var page = pageOf(7);
        closestPageIs(CompetitionFilter.NONE, page);
        when(competitionView.getTextForCompetitionsPage(page, CompetitionFilter.NONE)).thenReturn("list");
        when(competitionView.getKeyboardForCompetitionsPage(page, CompetitionFilter.NONE)).thenReturn(backToCompetition);

        facade.showCompetitions(CHAT_ID, CompetitionListAction.RESET, -1, null);

        assertThat(sentTexts()).containsExactly("list");
        assertThat(rememberedState()).isEqualTo(new CompetitionListState(CompetitionFilter.NONE, 7));
    }

    @Test
    void numberedPageEditsTheMessageWithThatPageAndKeepsFilters() {
        var filter = new CompetitionFilter("Київ", 0, 0, FilledMode.ALL);
        stateIs(filter, 0);
        var page = pageOf(2);
        when(competitionService.getPagedCompetitions(2, PAGE_SIZE, filter)).thenReturn(page);
        when(competitionView.getTextForCompetitionsPage(page, filter)).thenReturn("page 2");

        facade.showCompetitions(CHAT_ID, CompetitionListAction.PAGE, 2, EDIT_MESSAGE_ID);

        var events = sentMessages();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getMessage()).isInstanceOf(EditMessageText.class);
        assertThat(sentTexts()).containsExactly("page 2");
        assertThat(rememberedState()).isEqualTo(new CompetitionListState(filter, 2));
    }

    @Test
    @DisplayName("a button of a list that is not remembered works as entering the menu")
    void unknownChatStartsFromScratch() {
        var page = pageOf(0);
        closestPageIs(CompetitionFilter.NONE, page);

        facade.showCompetitions(CHAT_ID, CompetitionListAction.CITY_NEXT, -1, EDIT_MESSAGE_ID);

        verify(cityRanking, never()).getCities(any());
        assertThat(rememberedState().filter()).isEqualTo(CompetitionFilter.NONE);
    }

    @Test
    void cityRotationOpensTheClosestPageOfTheNewFilter() {
        stateIs(CompetitionFilter.NONE, 3);
        when(cityRanking.getCities(any())).thenReturn(List.of("Київ", "Львів"));
        var filter = new CompetitionFilter("Київ", 0, 0, FilledMode.ALL);
        closestPageIs(filter, pageOf(1));

        facade.showCompetitions(CHAT_ID, CompetitionListAction.CITY_NEXT, -1, EDIT_MESSAGE_ID);

        assertThat(rememberedState()).isEqualTo(new CompetitionListState(filter, 1));
    }

    @Test
    void cityRotationBackwardFromAnyGoesToTheLastCity() {
        stateIs(CompetitionFilter.NONE, 0);
        when(cityRanking.getCities(any())).thenReturn(List.of("Київ", "Львів"));
        var filter = new CompetitionFilter("Львів", 0, 0, FilledMode.ALL);
        closestPageIs(filter, pageOf(0));

        facade.showCompetitions(CHAT_ID, CompetitionListAction.CITY_PREVIOUS, -1, EDIT_MESSAGE_ID);

        assertThat(rememberedState().filter()).isEqualTo(filter);
    }

    @Test
    void monthAndFilledRotationsChangeOnlyTheirOwnFilter() {
        var start = new CompetitionFilter("Київ", 12, 0, FilledMode.ALL);
        stateIs(start, 0);
        closestPageIs(start.withMonth(0), pageOf(0));
        facade.showCompetitions(CHAT_ID, CompetitionListAction.MONTH_NEXT, -1, EDIT_MESSAGE_ID);
        assertThat(rememberedState().filter()).isEqualTo(new CompetitionFilter("Київ", 0, 0, FilledMode.ALL));

        closestPageIs(start.withMonth(0).withFilled(FilledMode.FILLED), pageOf(0));
        facade.showCompetitions(CHAT_ID, CompetitionListAction.FILLED_NEXT, -1, EDIT_MESSAGE_ID);
        assertThat(rememberedState().filter()).isEqualTo(new CompetitionFilter("Київ", 0, 0, FilledMode.FILLED));
    }

    @Test
    @DisplayName("year: from any either arrow opens the current year, then the arrows walk through the years and any")
    void yearRotationStartsFromTheCurrentYear() {
        var thisYear = LocalDate.now().getYear();
        stateIs(CompetitionFilter.NONE, 0);
        when(competitionService.getMinAndMaxYear()).thenReturn(new YearRange(String.valueOf(thisYear - 1), String.valueOf(thisYear + 1)));
        closestPageIs(CompetitionFilter.NONE.withYear(thisYear), pageOf(0));
        facade.showCompetitions(CHAT_ID, CompetitionListAction.YEAR_PREVIOUS, -1, EDIT_MESSAGE_ID);
        assertThat(rememberedState().filter().year()).isEqualTo(thisYear);

        closestPageIs(CompetitionFilter.NONE.withYear(thisYear + 1), pageOf(0));
        facade.showCompetitions(CHAT_ID, CompetitionListAction.YEAR_NEXT, -1, EDIT_MESSAGE_ID);
        assertThat(rememberedState().filter().year()).isEqualTo(thisYear + 1);

        closestPageIs(CompetitionFilter.NONE, pageOf(0));
        facade.showCompetitions(CHAT_ID, CompetitionListAction.YEAR_NEXT, -1, EDIT_MESSAGE_ID);
        assertThat(rememberedState().filter().year()).isZero();
    }

    @Test
    void monthFromAnyOpensTheCurrentMonthWhicheverArrowIsPressed() {
        var thisMonth = LocalDate.now().getMonthValue();
        stateIs(CompetitionFilter.NONE, 0);
        closestPageIs(CompetitionFilter.NONE.withMonth(thisMonth), pageOf(0));

        facade.showCompetitions(CHAT_ID, CompetitionListAction.MONTH_PREVIOUS, -1, EDIT_MESSAGE_ID);

        assertThat(rememberedState().filter().month()).isEqualTo(thisMonth);
    }

    @Test
    void todayKeepsFiltersAndJumpsToTheClosestPage() {
        var filter = new CompetitionFilter(null, 5, 0, FilledMode.ALL);
        stateIs(filter, 9);
        closestPageIs(filter, pageOf(2));

        facade.showCompetitions(CHAT_ID, CompetitionListAction.TODAY, 9, EDIT_MESSAGE_ID);

        assertThat(rememberedState()).isEqualTo(new CompetitionListState(filter, 2));
    }

    @Test
    @DisplayName("keep shows the list on the page and with the filters the user left")
    void keepReturnsToTheRememberedPage() {
        var filter = new CompetitionFilter("Київ", 5, 0, FilledMode.NOT_FILLED);
        stateIs(filter, 4);
        when(competitionService.getPagedCompetitions(4, PAGE_SIZE, filter)).thenReturn(pageOf(4));

        facade.showCompetitions(CHAT_ID, CompetitionListAction.KEEP, -1, EDIT_MESSAGE_ID);

        verify(competitionService).getPagedCompetitions(4, PAGE_SIZE, filter);
        assertThat(rememberedState()).isEqualTo(new CompetitionListState(filter, 4));
    }

    @Test
    void stateOfOneChatDoesNotAffectAnother() {
        stateIs(new CompetitionFilter("Київ", 0, 0, FilledMode.ALL), 3);

        assertThat(listStateHolder.find("another chat", Instant.now())).isEmpty();
    }

    // ---- one competition

    @Test
    @DisplayName("a filled competition shows details and the three search buttons")
    void filledCompetitionHasSearchButtons() {
        competition.addDay(day(1));
        when(competitionView.info(competition)).thenReturn("info|");
        when(competitionView.details(competition)).thenReturn("details");

        facade.showCompetition(CHAT_ID, COMPETITION_ID, null);

        assertThat(sentTexts()).containsExactly("info|details" + MessageCreator.END_LINE);
        var keyboard = (InlineKeyboardMarkup) ((SendMessage) sentMessages().get(0).getMessage()).getReplyMarkup();
        assertThat(callbacksOf(keyboard)).containsExactly(
                KEEP_LIST,
                "/searchbybibnumber {\"ci\":\"5\"}",
                "/searchbyname 5",
                "/searchbycoach 5");
    }

    @Test
    @DisplayName("a competition without days shows the not-filled text and only the back button")
    void notFilledCompetitionHasOnlyBackButton() {
        when(competitionView.info(competition)).thenReturn("info|");
        when(competitionView.notFilledInfo()).thenReturn("not filled");

        facade.showCompetition(CHAT_ID, COMPETITION_ID, null);

        assertThat(sentTexts()).containsExactly("info|not filled");
        var keyboard = (InlineKeyboardMarkup) ((SendMessage) sentMessages().get(0).getMessage()).getReplyMarkup();
        assertThat(callbacksOf(keyboard)).containsExactly(KEEP_LIST);
    }

    @Test
    void unknownCompetitionAnswersNotFoundWithBackToList() {
        facade.showCompetition(CHAT_ID, 999L, null);

        assertThat(sentTexts()).containsExactly(NOT_FOUND);
        var keyboard = (InlineKeyboardMarkup) ((SendMessage) sentMessages().get(0).getMessage()).getReplyMarkup();
        assertThat(callbacksOf(keyboard)).containsExactly(KEEP_LIST);
    }

    // ---- start of a search arms the dialog state

    @Test
    void startSearchByNameArmsStateAndShowsPrompt() {
        when(searchView.findByName(competition)).thenReturn("enter name");

        facade.startSearchByName(CHAT_ID, COMPETITION_ID, null);

        assertThat(stateService.getState(CHAT_ID)).isEqualTo(CommandSearchByNameWithName.getTextForState(COMPETITION_ID));
        assertThat(sentTexts()).containsExactly("enter name");
    }

    @Test
    void startSearchByCoachArmsStateAndShowsPrompt() {
        when(searchView.findByCoach(competition)).thenReturn("enter coach");

        facade.startSearchByCoach(CHAT_ID, COMPETITION_ID, null);

        assertThat(stateService.getState(CHAT_ID)).isEqualTo(CommandSearchByCoachWithName.getTextForState(COMPETITION_ID));
        assertThat(sentTexts()).containsExactly("enter coach");
    }

    @Test
    void startSearchByBibArmsStateAndShowsPromptFromContentGenerator() {
        facade.startSearchByBibNumber(CHAT_ID, COMPETITION_ID, null);

        assertThat(stateService.getState(CHAT_ID)).isEqualTo(CommandSearchByBibNumberWithBib.getTextForState(COMPETITION_ID));
        assertThat(sentTexts()).containsExactly(SCREEN_TEXT);
    }

    @Test
    void startSearchOfUnknownCompetitionDoesNotArmState() {
        facade.startSearchByName(CHAT_ID, 999L, null);

        assertThat(stateService.getState(CHAT_ID)).isNull();
        assertThat(sentTexts()).containsExactly(NOT_FOUND);
    }

    // ---- search by surname

    @ParameterizedTest(name = "[{index}] \"{0}\" is rejected with: {1}")
    @CsvSource(delimiter = '|', value = {
            "|Ви не вказали прізвище",
            "ab|Ви вказали занадто коротке прізвище",
            "Ivan123|Ви вказали некоректне прізвище",
    })
    void invalidSurnameIsRejectedAndSearchStaysArmed(String name, String expectedMessage) {
        facade.searchingByName(CHAT_ID, nameRequest(COMPETITION_ID, name == null ? "" : name), null);

        var texts = sentTexts();
        assertThat(texts).hasSize(2);
        assertThat(texts.get(0)).isEqualTo(expectedMessage);
        assertThat(texts.get(1)).contains(INPUT_SURNAME);
        assertThat(stateService.getState(CHAT_ID)).isEqualTo(CommandSearchByNameWithName.getTextForState(COMPETITION_ID));
        verify(heatLineService, never()).getHeatLinesInCompetitionByParticipantSurname(anyLong(), anyString());
    }

    @Test
    @DisplayName("an interrupted thread does not lose the prompt and stays interrupted for the caller")
    void promptIsSentAndInterruptionIsKept() {
        Thread.currentThread().interrupt();
        try {
            facade.searchingByName(CHAT_ID, nameRequest(COMPETITION_ID, "ab"), null);

            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        } finally {
            Thread.interrupted();
        }
        assertThat(sentTexts()).hasSize(2);
        assertThat(sentTexts().get(1)).contains(INPUT_SURNAME);
    }

    @Test
    void surnameSearchInUnknownCompetitionAnswersNotFound() {
        facade.searchingByName(CHAT_ID, nameRequest(999L, "Petrenko"), null);

        assertThat(sentTexts()).containsExactly(NOT_FOUND);
    }

    @Test
    void surnameWithoutMatchesAnswersNobodyFoundAndOffersToSearchAgain() {
        when(heatLineService.getHeatLinesInCompetitionByParticipantSurname(COMPETITION_ID, "Petrenko")).thenReturn(List.of());

        facade.searchingByName(CHAT_ID, nameRequest(COMPETITION_ID, "Petrenko"), null);

        var texts = sentTexts();
        assertThat(texts).hasSize(2);
        assertThat(texts.get(0)).isEqualTo("Учасників не знайдено");
        assertThat(texts.get(1)).contains(INPUT_SURNAME);
    }

    @Test
    @DisplayName("each found participant gets his own card, then the 'search more' prompt")
    void foundParticipantsGetOneCardEach() {
        when(heatLineService.getHeatLinesInCompetitionByParticipantSurname(COMPETITION_ID, "Petrenko"))
                .thenReturn(linesOfParticipants(2));

        facade.searchingByName(CHAT_ID, nameRequest(COMPETITION_ID, "Petrenko"), null);

        var texts = sentTexts();
        assertThat(texts).hasSize(3);
        assertThat(texts.subList(0, 2)).containsOnly(SCREEN_TEXT);
        assertThat(texts.get(2)).contains(INPUT_SURNAME);
        verify(generator, org.mockito.Mockito.times(2)).getContainer(any(Object[].class));
    }

    @Test
    void tooManyParticipantsAsksForFullerSurnameInsteadOfCards() {
        when(heatLineService.getHeatLinesInCompetitionByParticipantSurname(COMPETITION_ID, "Petrenko"))
                .thenReturn(linesOfParticipants(MAX_PARTICIPANTS_SIZE_TO_FIND + 1));

        facade.searchingByName(CHAT_ID, nameRequest(COMPETITION_ID, "Petrenko"), null);

        var texts = sentTexts();
        assertThat(texts).hasSize(2);
        assertThat(texts.get(0)).isEqualTo("Знайдено забагато спортсменів. Введіть повніше прізвище");
        verify(generator, never()).getContainer(any(Object[].class));
    }

    @Test
    void cardOfSubscribedParticipantIsBuiltWithSubscribedFlag() {
        var lines = linesOfParticipants(1);
        var found = lines.get(0).getParticipant();
        when(heatLineService.getHeatLinesInCompetitionByParticipantSurname(COMPETITION_ID, "Petrenko")).thenReturn(lines);
        when(subscribeFacade.isSubscribed(CHAT_ID, found)).thenReturn(true);

        facade.searchingByName(CHAT_ID, nameRequest(COMPETITION_ID, "Petrenko"), null);

        verify(generator).getContainer(found, competition, lines, true);
    }

    // ---- search by bib

    @ParameterizedTest(name = "[{index}] bib \"{0}\" is rejected with: {1}")
    @CsvSource(delimiter = '|', value = {
            "|Ви не вказали біб-номер",
            "12a|Ви вказали некоректний біб-номер",
    })
    void invalidBibIsRejected(String bib, String expectedMessage) {
        facade.searchingByBibNumber(CHAT_ID, "{\"id\":\"5\",\"bib\":\"" + (bib == null ? "" : bib) + "\"}", null);

        var texts = sentTexts();
        assertThat(texts).hasSize(2);
        assertThat(texts.get(0)).isEqualTo(expectedMessage);
        assertThat(texts.get(1)).contains(INPUT_BIB);
        verify(heatLineService, never()).getHeatLinesInCompetitionByBib(anyLong(), anyString());
    }

    @Test
    void bibSearchShowsCardOfTheOwnerOfTheNumber() {
        when(heatLineService.getHeatLinesInCompetitionByBib(COMPETITION_ID, "15")).thenReturn(linesOfParticipants(1));

        facade.searchingByBibNumber(CHAT_ID, "{\"id\":\"5\",\"bib\":\" 15 \"}", null);

        var texts = sentTexts();
        assertThat(texts).hasSize(2);
        assertThat(texts.get(0)).isEqualTo(SCREEN_TEXT);
        assertThat(texts.get(1)).contains(INPUT_BIB);
    }

    @Test
    void bibSearchWithTooManyOwnersAsksNothingButToSearchAgain() {
        when(heatLineService.getHeatLinesInCompetitionByBib(COMPETITION_ID, "15"))
                .thenReturn(linesOfParticipants(MAX_PARTICIPANTS_SIZE_TO_FIND + 1));

        facade.searchingByBibNumber(CHAT_ID, "{\"id\":\"5\",\"bib\":\"15\"}", null);

        var texts = sentTexts();
        assertThat(texts).hasSize(2);
        assertThat(texts.get(0)).isEqualTo("Знайдено забагато спортсменів під цим номером");
        assertThat(texts.get(1)).contains(INPUT_BIB);
        verify(generator, never()).getContainer(any(Object[].class));
    }

    @Test
    void bibWithoutOwnerSaysNobodyWithThisNumber() {
        when(heatLineService.getHeatLinesInCompetitionByBib(COMPETITION_ID, "99")).thenReturn(List.of());

        facade.searchingByBibNumber(CHAT_ID, "{\"id\":\"5\",\"bib\":\"99\"}", null);

        assertThat(sentTexts().get(0)).isEqualTo("Учасників з номером 99 не знайдено");
    }

    // ---- search by coach

    @Test
    void coachSearchInUnknownCompetitionAnswersNotFound() {
        facade.searchingByCoachWithName(CHAT_ID, "{\"id\":\"999\",\"coachName\":\"Ivanov\"}", null);

        assertThat(sentTexts()).containsExactly(NOT_FOUND);
    }

    @Test
    void tooShortCoachNameIsRejectedAndSearchStaysArmed() {
        facade.searchingByCoachWithName(CHAT_ID, "{\"id\":\"5\",\"coachName\":\"Iv\"}", null);

        var texts = sentTexts();
        assertThat(texts.get(0)).isEqualTo("Ви вказали занадто коротке прізвище");
        assertThat(texts.get(1)).contains(INPUT_SURNAME);
        verify(coachService, never()).searchByNamePartialMatch(anyString());
        assertThat(stateService.getState(CHAT_ID)).isEqualTo(CommandSearchByCoachWithName.getTextForState(COMPETITION_ID));
    }

    @Test
    void unknownCoachAnswersNotFoundAndOffersToSearchAgain() {
        when(coachService.searchByNamePartialMatch("Ivanov")).thenReturn(List.of());

        facade.searchingByCoachWithName(CHAT_ID, "{\"id\":\"5\",\"coachName\":\"Ivanov\"}", null);

        var texts = sentTexts();
        assertThat(texts).hasSize(2);
        assertThat(texts.get(0)).isEqualTo("Тренера не знайдено.");
        assertThat(texts.get(1)).contains(INPUT_SURNAME);
        assertThat(stateService.getState(CHAT_ID)).isEqualTo(CommandSearchByCoachWithName.getTextForState(COMPETITION_ID));
    }

    @Test
    void coachSearchShowsHeaderWithParticipantsOfEachFoundCoach() {
        var coach = new CoachEntity();
        coach.setId(3L);
        when(coachService.searchByNamePartialMatch("Ivanov")).thenReturn(List.of(coach));
        var lines = linesOfParticipants(2);
        when(heatLineService.getHeatLinesInCompetitionWhereCoachIs(COMPETITION_ID, 3L)).thenReturn(lines);
        when(searchView.foundParticipantHeader(coach, lines, competition)).thenReturn("coach header|");
        when(participantView.info(any())).thenReturn("participant|");
        when(heatLineView.heatLinesListInfo(any(), any())).thenReturn(List.of("line|"));

        facade.searchingByCoachWithName(CHAT_ID, "{\"id\":\"5\",\"coachName\":\"Ivanov\"}", null);

        var texts = sentTexts();
        assertThat(texts).hasSize(2);
        assertThat(texts.get(0)).startsWith("coach header|").contains("participant|").contains("line|");
        assertThat(texts.get(1)).contains(INPUT_SURNAME);
    }

    @Test
    @DisplayName("a long coach list is split so that every message stays under the Telegram limit and repeats the header")
    void longCoachResultIsSplitIntoChunks() {
        var coach = new CoachEntity();
        coach.setId(3L);
        when(coachService.searchByNamePartialMatch("Ivanov")).thenReturn(List.of(coach));
        var lines = linesOfParticipants(4);
        when(heatLineService.getHeatLinesInCompetitionWhereCoachIs(COMPETITION_ID, 3L)).thenReturn(lines);
        when(searchView.foundParticipantHeader(coach, lines, competition)).thenReturn("header|");
        when(participantView.info(any())).thenReturn("p".repeat(1500));
        when(heatLineView.heatLinesListInfo(any(), any())).thenReturn(List.of());

        facade.searchingByCoachWithName(CHAT_ID, "{\"id\":\"5\",\"coachName\":\"Ivanov\"}", null);

        var texts = sentTexts();
        var chunks = texts.subList(0, texts.size() - 1);
        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks).allSatisfy(chunk -> {
            assertThat(chunk).startsWith("header|");
            assertThat(chunk.length()).isLessThan(com.dp_ua.iksparser.configuration.Constants.MAX_CHUNK_SIZE);
        });
    }

    // ---- participation details of one athlete

    @Test
    void participationDetailsOfUnknownParticipantFail() {
        when(participantService.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> facade.showAthleteCompetitionParticipationDetails(CHAT_ID, null, 1L, COMPETITION_ID))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void participationDetailsOfUnknownCompetitionFail() {
        when(participantService.findById(1L)).thenReturn(Optional.of(participant(1L)));

        assertThatThrownBy(() -> facade.showAthleteCompetitionParticipationDetails(CHAT_ID, null, 1L, 999L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void participationDetailsAreEditedInPlace() {
        var athlete = participant(1L);
        when(participantService.findById(1L)).thenReturn(Optional.of(athlete));
        when(heatLineService.getHeatLinesInCompetitionByParticipantId(COMPETITION_ID, 1L)).thenReturn(List.of());

        facade.showAthleteCompetitionParticipationDetails(CHAT_ID, EDIT_MESSAGE_ID, 1L, COMPETITION_ID);

        var events = sentMessages();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getMessage()).isInstanceOf(EditMessageText.class);
    }

    // ---- competition list update and statistics

    @Test
    @DisplayName("competitions of a participant are taken from his heat lines, each competition once")
    void competitionsOfParticipantAreDistinct() {
        var athlete = participant(3L);
        var first = competition(1L);
        var second = competition(2L);
        athlete.addHeatLine(heatLineIn(first));
        athlete.addHeatLine(heatLineIn(first));
        athlete.addHeatLine(heatLineIn(second));
        var firstDto = new CompetitionDto();
        var secondDto = new CompetitionDto();
        when(competitionService.toDTO(first)).thenReturn(firstDto);
        when(competitionService.toDTO(second)).thenReturn(secondDto);

        var result = facade.getCompetitionsForParticipant(athlete);

        assertThat(result).containsExactly(firstDto, secondDto);
    }

    private static HeatLineEntity heatLineIn(CompetitionEntity competition) {
        var line = heatLine(participant(3L), 1);
        var heat = heat();
        line.setHeat(heat);
        var event = event();
        heat.setEvent(event);
        event.setDay(day(1, competition));
        return line;
    }

    @Test
    void updateCompetitionsListSavesEveryParsedCompetition() throws Throwable {
        var parsed = IntStream.rangeClosed(1, 3).mapToObj(id -> competition(id)).toList();
        when(mainParser.parseCompetitions(2025)).thenReturn(parsed);

        facade.updateCompetitionsList(2025);

        parsed.forEach(item -> verify(competitionService).saveOrUpdate(item));
        verify(competitionService).flush();
    }

    @Test
    void infoAboutCompetitionsCountsAllAndFilled() {
        when(competitionService.count()).thenReturn(10L);
        when(competitionService.getFilledCompetitions()).thenReturn(List.of(competition, competition));
        var years = new com.dp_ua.iksparser.service.YearRange("2020", "2025");
        when(competitionService.getMinAndMaxYear()).thenReturn(years);
        when(competitionView.getCompetitionsInfo(10L, 2, years)).thenReturn("stats");

        assertThat(facade.getInfoAboutCompetitions()).isEqualTo("stats");
    }
}
