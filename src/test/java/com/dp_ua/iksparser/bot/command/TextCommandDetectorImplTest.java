package com.dp_ua.iksparser.bot.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.dp_ua.iksparser.bot.Bot;
import com.dp_ua.iksparser.exception.NotForMeException;

import lombok.SneakyThrows;

class TextCommandDetectorImplTest {

    private static final String BOT_NAME = "testBot";

    private final TestCommand testCommand = new TestCommand();
    private TextCommandDetectorImpl detector;

    @BeforeEach
    void setUp() {
        var commandProvider = mock(CommandProvider.class);
        when(commandProvider.getCommands()).thenReturn(List.of(testCommand));
        var bot = mock(Bot.class);
        when(bot.getBotUsername()).thenReturn(BOT_NAME);
        detector = new TextCommandDetectorImpl(bot, commandProvider);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/test", "/test@testBot", "/TEST", "/test some text"})
    @SneakyThrows
    void shouldParseCommand_VariousCases(String text) {
        assertThat(detector.getParsedCommands(text)).containsExactly(testCommand);
    }

    @Test
    @SneakyThrows
    void nullTextIsNotACommand() {
        assertThat(detector.getParsedCommands(null)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "a", "/a"})
    @SneakyThrows
    void tooShortTextIsNotACommand(String text) {
        assertThat(detector.getParsedCommands(text)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"test", "hello there", "test@testBot"})
    @SneakyThrows
    void textWithoutSlashIsNotACommand(String text) {
        assertThat(detector.getParsedCommands(text)).isEmpty();
    }

    @Test
    @SneakyThrows
    void unknownCommandGivesNoCommands() {
        assertThat(detector.getParsedCommands("/tweets")).isEmpty();
    }

    @Test
    void shouldGetException_whenWrongBotName() {
        assertThrows(NotForMeException.class, () -> detector.getParsedCommands("/test@otherBot"));
    }
}
