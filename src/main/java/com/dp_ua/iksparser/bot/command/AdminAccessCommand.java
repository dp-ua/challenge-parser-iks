package com.dp_ua.iksparser.bot.command;

import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;

import com.dp_ua.iksparser.bot.Icon;
import com.dp_ua.iksparser.bot.message.Message;
import com.dp_ua.iksparser.configuration.TelegramBotProperties;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public abstract class AdminAccessCommand extends BaseCommand {

    @Autowired
    TelegramBotProperties botProperties;

    @Override
    public void execute(Message message) {
        var chatId = message.getChatId();
        if (!isAdmin(chatId)) {
            log.info("Access denied for chatId: {}", chatId);
            sendCallbackForMessage(message, Icon.DENIED + " Access denied " + Icon.DENIED);
            return;
        }
        super.execute(message);
    }

    /**
     * One line for the {@code /admin} list: the call with its arguments and what it does. Empty means the command
     * is not listed.
     */
    public String adminDescription() {
        return "";
    }

    /** Ready calls offered as buttons by {@code /admin}: only those that need no further input. */
    public List<AdminButton> adminButtons() {
        return List.of();
    }

    /** @param text the caption of the button; @param call the full command text sent when it is pressed */
    public record AdminButton(String text, String call) {
    }

    private boolean isAdmin(String chatId) {
        log.debug("Checking admin access for chatId: {}", chatId);
        return Objects.nonNull(chatId) && botProperties.isAdmin(chatId);
    }

}