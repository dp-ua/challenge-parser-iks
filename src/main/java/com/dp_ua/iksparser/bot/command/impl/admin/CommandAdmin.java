package com.dp_ua.iksparser.bot.command.impl.admin;

import static com.dp_ua.iksparser.service.MessageCreator.SERVICE;

import java.util.Comparator;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import com.dp_ua.iksparser.bot.command.AdminAccessCommand;
import com.dp_ua.iksparser.bot.command.AdminAccessCommand.AdminButton;
import com.dp_ua.iksparser.bot.command.CommandProvider;
import com.dp_ua.iksparser.bot.message.Message;

import lombok.extern.slf4j.Slf4j;

/**
 * Lists the admin commands with what they do and offers the ready calls as buttons. The list is built from the
 * commands themselves, so a new admin command appears here as soon as it describes itself.
 */
@Slf4j
@Component
public class CommandAdmin extends AdminAccessCommand {
    public static final String command = "admin";
    static final String HEADER = "Admin commands:";

    // lazy: the provider holds every command, this one included
    @Autowired
    @Lazy
    CommandProvider commandProvider;

    @Override
    protected String getTextForCallBackAnswer(Message message) {
        return null;
    }

    @Override
    protected void perform(Message message) {
        var listed = listedCommands();
        var event = SERVICE.getSendMessageEvent(
                message.getChatId(), text(listed), keyboard(listed), message.getEditMessageId());
        publisher.publishEvent(event);
    }

    private List<AdminAccessCommand> listedCommands() {
        return commandProvider.getCommands().stream()
                .filter(AdminAccessCommand.class::isInstance)
                .map(AdminAccessCommand.class::cast)
                .filter(admin -> StringUtils.isNotBlank(admin.adminDescription()))
                .sorted(Comparator.comparing(AdminAccessCommand::command))
                .toList();
    }

    private static String text(List<AdminAccessCommand> listed) {
        // the message is sent as Markdown: descriptions must not contain its control characters (*, _, [, `)
        var lines = listed.stream().map(AdminAccessCommand::adminDescription).toList();
        return HEADER + "\n\n" + String.join("\n\n", lines);
    }

    private static InlineKeyboardMarkup keyboard(
            List<AdminAccessCommand> listed) {
        var rows = listed.stream()
                .flatMap(admin -> admin.adminButtons().stream())
                .map(CommandAdmin::row)
                .toList();
        var keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        return keyboard;
    }

    private static List<InlineKeyboardButton> row(
            AdminButton button) {
        return List.of(SERVICE.getKeyboardButton(button.text(), button.call()));
    }

    @Override
    public String adminDescription() {
        return "/admin - this list";
    }

    @Override
    public String command() {
        return command;
    }
}
