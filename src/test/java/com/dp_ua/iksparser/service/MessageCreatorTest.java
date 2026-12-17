package com.dp_ua.iksparser.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MessageCreatorTest {

    MessageCreator service;

    @BeforeEach
    void setUp() {
        service = MessageCreator.SERVICE;
    }

    @Test
    void shouldRemoveDuplicates() {
        List<String> inputList = new ArrayList<>();
        inputList.add("apple");
        inputList.add("banana");
        inputList.add("apple");
        inputList.add("orange");
        inputList.add("banana");

        List<String> expectedList = new ArrayList<>();
        expectedList.add("apple");
        expectedList.add("banana");
        expectedList.add("orange");

        var actualList = service.removeDuplicates(inputList);
        assertEquals(expectedList, actualList);
    }

    @Test
    void apostropheIsReplacedByTypographicOne() {
        assertEquals("О’Коннор", service.maskApostrof("О'Коннор"));
    }

    @Test
    void hideKeyboardHasOneButtonThatDeletesTheMessage() {
        var rows = service.getHideMessageKeyboard("Done").getKeyboard();

        assertEquals(1, rows.size());
        assertEquals("/deletemessage", rows.get(0).get(0).getCallbackData());
        assertTrue(rows.get(0).get(0).getText().startsWith("Done"));
    }

    @Test
    void mainButtonOpensTheMenu() {
        var row = service.getMainButton();

        assertEquals(1, row.size());
        assertEquals("/menu", row.get(0).getCallbackData());
    }

    @Test
    void callbackAnswerCarriesQueryIdAndText() {
        var event = service.getAnswerCallbackQuery("query-1", "text");

        var answer = (org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery) event.getMessage();
        assertEquals("query-1", answer.getCallbackQueryId());
        assertEquals("text", answer.getText());
    }

}
