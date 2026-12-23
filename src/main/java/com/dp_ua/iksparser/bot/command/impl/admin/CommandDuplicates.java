package com.dp_ua.iksparser.bot.command.impl.admin;

import java.util.List;

import com.dp_ua.iksparser.bot.command.AdminAccessCommand;
import com.dp_ua.iksparser.bot.message.Message;
import com.dp_ua.iksparser.service.db.DbServiceOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CommandDuplicates extends AdminAccessCommand {
    private static final String command = "duplicates";
    @Autowired
    DbServiceOperation dbServiceOperation;

    @Override
    protected String getTextForCallBackAnswer(Message message) {
        return "";
    }

    @Override
    protected void perform(Message message) {
        dbServiceOperation.operateParticipantsDuplicates();
        dbServiceOperation.operateCompetitionsDuplicates();
    }

    @Override
    public String adminDescription() {
        return "/duplicates - find and merge duplicate participants and competitions";
    }

    @Override
    public List<AdminButton> adminButtons() {
        return List.of(new AdminButton("Merge duplicates", "/" + command));
    }

    @Override
    public String command() {
        return command;
    }
}
