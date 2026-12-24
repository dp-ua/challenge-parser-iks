package com.dp_ua.iksparser.bot.command.impl.participants;

import com.dp_ua.iksparser.bot.Icon;
import com.dp_ua.iksparser.bot.abilities.action.ActionController;
import com.dp_ua.iksparser.bot.abilities.action.ActionType;
import com.dp_ua.iksparser.bot.abilities.participant.ParticipantFacade;
import com.dp_ua.iksparser.bot.command.BaseCommand;
import com.dp_ua.iksparser.bot.message.Message;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.springframework.stereotype.Component;

import static com.dp_ua.iksparser.bot.command.CommandArgumentName.*;


@Component
@ToString
@RequiredArgsConstructor
public class CommandParticipantDetails extends BaseCommand {
    private final static String command = "shpartdet"; // show participant details
    private final boolean isInTextCommand = false;
    private final ParticipantFacade participantsFacade;
    private final ActionController actionController;

    @Override
    public String command() {
        return command;
    }

    @Override
    protected String getTextForCallBackAnswer(Message message) {
        return Icon.ATHLETE + " Атлети " + Icon.ATHLETE;
    }

    @Override
    protected void perform(Message message) {
        var chatId = message.getChatId();
        var commandArgument = getCommandArgumentString(message.getMessageText());
        actionController.performIfPresent(chatId, commandArgument);
        participantsFacade.showParticipantDetails(chatId, commandArgument, message.getEditMessageId());
    }

    public static String getCallbackCommand(int page, long id) {
        return "/" + command + " {\"" + PAGE.getValue() + "\":\"" + page + "\",\"" + PARTICIPANT_ID.getValue() + "\":\"" + id + "\"}";
    }

    public static String getCallbackCommand(int page, long id, ActionType action) {
        return "/" + command
                + " {\"" + PAGE.getValue() + "\":\"" + page
                + "\",\"" + PARTICIPANT_ID.getValue() + "\":\"" + id
                + "\",\"" + ACTION.getValue() + "\":\"" + action
                + "\"}";
    }
}