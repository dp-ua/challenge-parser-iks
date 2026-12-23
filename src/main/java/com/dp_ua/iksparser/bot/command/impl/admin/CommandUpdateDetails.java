package com.dp_ua.iksparser.bot.command.impl.admin;

import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.dp_ua.iksparser.bot.command.AdminAccessCommand;
import com.dp_ua.iksparser.bot.controller.BotController;
import com.dp_ua.iksparser.bot.message.Message;
import com.dp_ua.iksparser.service.cron.CronCompetitionUpdater;

import lombok.extern.slf4j.Slf4j;

/**
 * Starts the loading of competition details (days, events, heats) on demand, outside the cron windows.
 */
@Slf4j
@Component
public class CommandUpdateDetails extends AdminAccessCommand {
    public static final String command = "updatedetails";
    public static final String MODE_CLOSEST = "closest";
    public static final String MODE_ALL = "all";
    static final String USAGE = "Usage: /updatedetails <competition id> | closest | all";

    @Autowired
    CronCompetitionUpdater updater;
    @Autowired
    BotController bot;

    @Override
    protected String getTextForCallBackAnswer(Message message) {
        return null;
    }

    @Override
    protected void perform(Message message) {
        var argument = getCommandArgumentString(message.getMessageText());
        var chatId = message.getChatId();
        if (MODE_CLOSEST.equals(argument)) {
            reply(chatId, "closest", updater.requestClosestUpdates());
        } else if (MODE_ALL.equals(argument)) {
            reply(chatId, "all", updater.requestAllUpdates());
        } else if (StringUtils.isNumeric(argument)) {
            replyForOne(chatId, Long.parseLong(argument));
        } else {
            log.warn("Unknown argument for updatedetails command: [{}]", argument);
            bot.sendMessageToUser(chatId, USAGE);
        }
    }

    private void reply(String chatId, String mode, int queued) {
        log.info("Update of competition details requested by the admin: mode {}, queued {}", mode, queued);
        bot.sendMessageToUser(chatId, "Queued for update (" + mode + "): " + queued);
    }

    private void replyForOne(String chatId, long competitionId) {
        var result = updater.requestUpdate(competitionId);
        log.info("[{}] Update of competition details requested by the admin: {}", competitionId, result);
        bot.sendMessageToUser(chatId, "Competition " + competitionId + ": " + describe(result));
    }

    private static String describe(CronCompetitionUpdater.ManualUpdateResult result) {
        return switch (result) {
            case QUEUED -> "queued for update";
            case ALREADY_QUEUED -> "already waiting in the queue or being updated";
            case NOT_FOUND -> "not found";
            case NO_USABLE_URL -> "has no usable page address, nothing to load";
        };
    }

    @Override
    public String adminDescription() {
        return "/updatedetails <id> | closest | all - load days, events and heats now: one competition (ignores the "
                + "update window and freezing), the closest ones, or all that are not frozen";
    }

    @Override
    public List<AdminButton> adminButtons() {
        return List.of(
                new AdminButton("Update closest", "/" + command + " " + MODE_CLOSEST),
                new AdminButton("Update all", "/" + command + " " + MODE_ALL));
    }

    @Override
    public String command() {
        return command;
    }
}
