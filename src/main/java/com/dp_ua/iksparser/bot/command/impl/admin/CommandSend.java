package com.dp_ua.iksparser.bot.command.impl.admin;

import java.util.Objects;

import com.dp_ua.iksparser.bot.command.AdminAccessCommand;
import com.dp_ua.iksparser.bot.controller.BotController;
import com.dp_ua.iksparser.bot.message.Message;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class CommandSend extends AdminAccessCommand {
    @Autowired
    BotController bot;

    private static final String command = "send";

    @Override
    protected String getTextForCallBackAnswer(Message message) {
        return null;
    }

    @Override
    protected void perform(Message message) {
        var textWithChatId = getCommandArgumentString(message.getMessageText());
        var chatId = parseChatIdFromArgument(textWithChatId);
        if (Objects.isNull(chatId)) {
            log.warn("Empty chatId for send command");
            return;
        }
        var text = getTextWithoutChatId(textWithChatId, chatId);
        if (!text.isEmpty()) {
            bot.sendMessageToUser(chatId, text);
        }
    }

    private String getTextWithoutChatId(String textWithChatId, String chatId) {
        return textWithChatId.replaceFirst(chatId, "").trim();
    }

    private String parseChatIdFromArgument(String text) {
        log.debug("parse chatId from argument: {}", text);
        var s = text.split(" ");
        if (s.length > 1) {
            return s[0];
        }
        return null;
    }

    @Override
    public String adminDescription() {
        return "/send <chatId> <text> - send a message from the bot to the chat";
    }

    @Override
    public String command() {
        return command;
    }
}