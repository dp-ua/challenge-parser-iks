package com.dp_ua.iksparser.bot.command.impl.competition;

import com.dp_ua.iksparser.bot.Icon;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionListAction;
import com.dp_ua.iksparser.bot.command.BaseCommand;
import com.dp_ua.iksparser.bot.message.Message;
import lombok.ToString;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import static com.dp_ua.iksparser.bot.command.CommandArgumentName.LIST_ACTION;
import static com.dp_ua.iksparser.bot.command.CommandArgumentName.PAGE;


@Component
@ToString
public class CommandCompetitions extends BaseCommand {
    public static final String command = "competitions";
    private static final String description = Icon.COMPETITION + " Список змагань";
    private final boolean isInTextCommand = false;
    @Autowired
    private CompetitionFacade competitionFacade;

    @Override
    public String description() {
        return description;
    }

    @Override
    public boolean isNeedToAddToMenu() {
        return true;
    }

    @Override
    public String command() {
        return command;
    }

    @Override
    protected String getTextForCallBackAnswer(Message message) {
        return Icon.PREVIOUS + " дивитись змагання " + Icon.NEXT;
    }

    @Override
    protected void perform(Message message) {
        var chatId = message.getChatId();
        var page = getPage(message);
        competitionFacade.showCompetitions(chatId, getAction(message, page), page, message.getEditMessageId());
    }

    private CompetitionListAction getAction(Message message, int page) {
        try {
            var code = parseArgumentFromFullText(message.getMessageText(), LIST_ACTION);
            return CompetitionListAction.fromCode(code).orElse(CompetitionListAction.RESET);
        } catch (Exception e) {
            return page == DEFAULT_NO_PAGE_ARGUMENT ? CompetitionListAction.RESET : CompetitionListAction.PAGE;
        }
    }

    private int getPage(Message message) {
        try {
            return Integer.parseInt(parseArgumentFromFullText(message.getMessageText(), PAGE));
        } catch (Exception e) {
            return DEFAULT_NO_PAGE_ARGUMENT;
        }
    }

    public static String getCallbackCommand(int page) {
        return SLASH +
                command +
                BRACKET_OPEN +
                paramPage(page) +
                BRACKET_CLOSE;
    }

    public static String getCallbackCommand(CompetitionListAction action) {
        return SLASH +
                command +
                BRACKET_OPEN +
                paramObject(LIST_ACTION, action.getCode()) +
                BRACKET_CLOSE;
    }

    public static String getCallbackCommand() {
        return getCallbackCommand(DEFAULT_NO_PAGE_ARGUMENT);
    }
}
