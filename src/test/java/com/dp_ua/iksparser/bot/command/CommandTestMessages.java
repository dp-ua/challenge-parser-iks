package com.dp_ua.iksparser.bot.command;

import com.dp_ua.iksparser.bot.message.Message;
import com.dp_ua.iksparser.bot.message.SelfMessage;

/** Factory of incoming messages for command tests. */
public final class CommandTestMessages {
    public static final String CHAT = "100";
    public static final Integer EDIT_MESSAGE_ID = 7;

    private CommandTestMessages() {
    }

    public static Message message(String text) {
        return message(CHAT, text, EDIT_MESSAGE_ID);
    }

    public static Message message(String chatId, String text, Integer editMessageId) {
        var message = new SelfMessage();
        message.setChatId(chatId);
        message.setMessageText(text);
        message.setEditMessageId(editMessageId);
        return message;
    }
}
