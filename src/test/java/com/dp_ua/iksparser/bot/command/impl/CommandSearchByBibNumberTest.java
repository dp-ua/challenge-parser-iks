package com.dp_ua.iksparser.bot.command.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CommandSearchByBibNumberTest {
CommandSearchByBibNumber command;
    @BeforeEach
    void setUp() {
        command = new CommandSearchByBibNumber();
    }

    @Test
    void shouldGenerateCorrectCallBackCommand() {
        var expected = "/searchbybibnumber {\"ci\":\"123\"}";
        var actual = CommandSearchByBibNumber.getCallbackCommand(123);
        assertEquals(expected, actual);
    }
}