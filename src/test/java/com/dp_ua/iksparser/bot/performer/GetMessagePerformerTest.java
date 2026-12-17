package com.dp_ua.iksparser.bot.performer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.dp_ua.iksparser.bot.abilities.StateService;
import com.dp_ua.iksparser.bot.command.CommandInterface;
import com.dp_ua.iksparser.bot.command.TextCommandDetectorService;
import com.dp_ua.iksparser.bot.event.GetMessageEvent;
import com.dp_ua.iksparser.bot.message.Message;
import com.dp_ua.iksparser.bot.message.SelfMessage;
import com.dp_ua.iksparser.exception.NotForMeException;
import com.dp_ua.iksparser.service.SqlPreprocessorService;

/** Routing of an incoming text: a command, or a plain text that continues the dialog state of the chat. */
class GetMessagePerformerTest {

    private static final String CHAT = "100";
    private static final String SEARCH_STATE = "/searchByName {}";

    private TextCommandDetectorService detector;
    private StateService stateService;
    private GetMessagePerformer performer;

    @BeforeEach
    void setUp() {
        detector = mock(TextCommandDetectorService.class);
        stateService = new StateService();
        performer = new GetMessagePerformer(detector, stateService, new SqlPreprocessorService());
    }

    private static GetMessageEvent eventWithText(String text) {
        var message = new SelfMessage();
        message.setChatId(CHAT);
        message.setMessageText(text);
        return new GetMessageEvent("test", message);
    }

    private CommandInterface commandFor(String text) throws Throwable {
        var command = mock(CommandInterface.class);
        when(detector.getParsedCommands(text)).thenReturn(List.of(command));
        return command;
    }

    @Test
    void command_isExecutedWithTheMessage() throws Throwable {
        var command = commandFor("/menu");
        var event = eventWithText("/menu");

        performer.onApplicationEvent(event);

        verify(command).execute(event.getMessage());
    }

    @Test
    @DisplayName("any command clears the waiting state of the chat, the state is not used for it")
    void command_resetsStateOfTheChat() throws Throwable {
        commandFor("/menu");
        stateService.setState(CHAT, SEARCH_STATE);

        performer.onApplicationEvent(eventWithText("/menu"));

        assertThat(stateService.getState(CHAT)).isNull();
    }

    @Test
    void severalCommandsInOneText_areAllExecuted() throws Throwable {
        var first = mock(CommandInterface.class);
        var second = mock(CommandInterface.class);
        when(detector.getParsedCommands("/a /b")).thenReturn(List.of(first, second));
        var event = eventWithText("/a /b");

        performer.onApplicationEvent(event);

        var order = inOrder(first, second);
        order.verify(first).execute(event.getMessage());
        order.verify(second).execute(event.getMessage());
    }

    @Test
    @DisplayName("a plain text with a state of the chat becomes the command of that state")
    void plainText_withState_isExecutedAsTheStateCommand() throws Throwable {
        when(detector.getParsedCommands("Petrenko")).thenReturn(List.of());
        var command = commandFor("/searchByName Petrenko");
        stateService.setState(CHAT, SEARCH_STATE);

        performer.onApplicationEvent(eventWithText("Petrenko"));

        var captor = ArgumentCaptor.forClass(Message.class);
        verify(command).execute(captor.capture());
        assertThat(captor.getValue().getChatId()).isEqualTo(CHAT);
        assertThat(captor.getValue().getMessageText()).isEqualTo("/searchByName Petrenko");
    }

    @Test
    @DisplayName("markdown characters typed by the user are removed before the text goes into the state command")
    void plainText_withState_isCleanedFromMarkdown() throws Throwable {
        when(detector.getParsedCommands("*Pet_renko*")).thenReturn(List.of());
        var command = commandFor("/searchByName Petrenko");
        stateService.setState(CHAT, SEARCH_STATE);

        performer.onApplicationEvent(eventWithText("*Pet_renko*"));

        verify(command).execute(any(Message.class));
    }

    @Test
    @DisplayName("the state works once: the next plain text finds no state")
    void state_isUsedOnlyOnce() throws Throwable {
        when(detector.getParsedCommands("Petrenko")).thenReturn(List.of());
        var command = commandFor("/searchByName Petrenko");
        stateService.setState(CHAT, SEARCH_STATE);

        performer.onApplicationEvent(eventWithText("Petrenko"));
        performer.onApplicationEvent(eventWithText("Petrenko"));

        verify(command).execute(any(Message.class));
    }

    @Test
    void plainText_withoutState_doesNothing() throws Throwable {
        when(detector.getParsedCommands("hello")).thenReturn(List.of());

        performer.onApplicationEvent(eventWithText("hello"));

        verify(detector).getParsedCommands("hello");
    }

    @Test
    void textNotForThisBot_isIgnored() throws Throwable {
        when(detector.getParsedCommands("/menu@OtherBot")).thenThrow(new NotForMeException("other bot"));

        assertThatCode(() -> performer.onApplicationEvent(eventWithText("/menu@OtherBot")))
                .doesNotThrowAnyException();
    }

    @Test
    void illegalArgument_isLoggedAndNotThrown() throws Throwable {
        when(detector.getParsedCommands("/bad")).thenThrow(new IllegalArgumentException("bad"));

        assertThatCode(() -> performer.onApplicationEvent(eventWithText("/bad"))).doesNotThrowAnyException();
    }

    @Test
    void failureOfACommand_isRethrown_andStateWasAlreadyReset() throws Throwable {
        var command = commandFor("/menu");
        doThrow(new IllegalStateException("boom")).when(command).execute(any(Message.class));
        stateService.setState(CHAT, SEARCH_STATE);

        assertThatThrownBy(() -> performer.onApplicationEvent(eventWithText("/menu")))
                .isInstanceOf(RuntimeException.class).hasRootCauseMessage("boom");
        verify(command).execute(any(Message.class));
        assertThat(stateService.getState(CHAT)).isNull();
    }

    @Test
    @DisplayName("the state of another chat is neither used nor reset")
    void stateOfAnotherChat_isUntouched() throws Throwable {
        when(detector.getParsedCommands("Petrenko")).thenReturn(List.of());
        stateService.setState("another-chat", SEARCH_STATE);

        performer.onApplicationEvent(eventWithText("Petrenko"));

        assertThat(stateService.getState("another-chat")).isEqualTo(SEARCH_STATE);
    }
}
