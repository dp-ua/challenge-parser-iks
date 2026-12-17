package com.dp_ua.iksparser.bot.command.impl.participants;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandShowFindAllParticipantsTest {
    CommandShowFindAllParticipants command;

    @BeforeEach
    public void setUp() {
        command = new CommandShowFindAllParticipants();
    }

    @Test
    void shouldGenerateCallBackCommand() {
        // given
        int page = 1;
        var search = "search";
        var expected = "/salps {\"pg\":\"1\",\"sh\":\"search\"}";
        // when
        var actual = CommandShowFindAllParticipants.getCallbackCommand(page, search);
        // then
        assertEquals(expected, actual);
    }

    @Test
    void shouldGenerateStateText() {
        // given
        int page = 1;
        var expected = "/salps {\"pg\":\"1\",\"sh\":\"{}\"}";
        // when
        var actual = CommandShowFindAllParticipants.getStateText(page);
        // then
        assertEquals(expected, actual);
    }
}