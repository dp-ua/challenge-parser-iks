package com.dp_ua.iksparser.service;

import com.dp_ua.iksparser.bot.abilities.response.ResponseContainer;
import com.dp_ua.iksparser.bot.command.impl.CommandDeleteMessage;
import com.dp_ua.iksparser.bot.command.impl.CommandMenu;
import com.dp_ua.iksparser.bot.event.SendMessageEvent;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.DeleteMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.dp_ua.iksparser.bot.Icon.*;
import static com.dp_ua.iksparser.bot.event.SendMessageEvent.MsgType.*;

public enum MessageCreator {
    SERVICE;
    public static final String END_LINE = "\n";
    public static final String BOLD = "*";
    public static final String SPACE = " ";
    public static final String SPACE_LONG = "   ";
    public static final String ITALIC = "_";
    public static final String CODE = "`";
    public static final String LINK = "[";
    public static final String LINK_END = "]";
    public static final String LINK_SEPARATOR = "(";
    public static final String LINK_SEPARATOR_END = ")";

    public List<InlineKeyboardButton> getBackButton(String callbackData) {
        List<InlineKeyboardButton> row = new ArrayList<>();
        var button = SERVICE.getKeyboardButton(
                BACK + " Назад", callbackData
        );
        row.add(button);
        return row;
    }

    public InlineKeyboardButton getNavPreviousPageButton(String callBackData) {
        return getKeyboardButton(PREVIOUS + " Попередня сторінка", callBackData);
    }

    public InlineKeyboardButton getNavNextPageButton(String callBackData) {
        return getKeyboardButton(NEXT + " Наступна сторінка", callBackData);
    }

    public InlineKeyboardMarkup getHideMessageKeyboard(String text) {
        var button = getKeyboardButton(
                text + ENOUGH,
                "/" + CommandDeleteMessage.command
        );
        return getKeyboard(List.of(List.of(button)));
    }

    /** Builds the inline keyboard from rows of buttons (the library wants its own row type); the row list stays mutable. */
    public InlineKeyboardMarkup getKeyboard(List<? extends List<InlineKeyboardButton>> rows) {
        return new InlineKeyboardMarkup(
                rows.stream().map(InlineKeyboardRow::new).collect(Collectors.toCollection(ArrayList::new)));
    }

    public List<InlineKeyboardButton> getMainButton() {
        List<InlineKeyboardButton> row = new ArrayList<>();
        var button = SERVICE.getKeyboardButton(
                MENU + " Меню", "/" + CommandMenu.command
        );
        row.add(button);
        return row;
    }


    public SendChatAction getChatAction(String chatId) {
        return SendChatAction.builder()
                .chatId(chatId)
                .action(ActionType.TYPING.toString())
                .build();
    }

    public DeleteMessage getDeleteMessage(String chatId, Integer messageId) {
        return DeleteMessage.builder()
                .chatId(chatId)
                .messageId(messageId)
                .build();
    }

    public EditMessageText getEditMessageText(String chatId, Integer messageId, String text, InlineKeyboardMarkup keyboard, boolean enableMarkdown) {
        var builder = EditMessageText.builder();
        var cleanText = maskApostrof(text);
        var message = builder
                .chatId(chatId)
                .messageId(messageId)
                .text(cleanText)
                .replyMarkup(keyboard)
                .build();
        message.enableMarkdown(enableMarkdown);
        message.disableWebPagePreview();
        return message;
    }

    public SendMessageEvent getSendMessageEvent(String chatId, String text, InlineKeyboardMarkup keyboard, Integer editMessageId) {
        if (Objects.nonNull(editMessageId)) {
            var editMessageText = getEditMessageText(chatId, editMessageId, text, keyboard, true);
            return new SendMessageEvent(this, editMessageText, EDIT_MESSAGE);
        } else {
            var sendMessage = getSendMessage(chatId, text, keyboard, true);
            return new SendMessageEvent(this, sendMessage, SEND_MESSAGE);
        }
    }

    public SendMessageEvent getSendMessageEvent(String chatId, Integer editMessageId, ResponseContainer content) {
        return getSendMessageEvent(chatId, content.getMessageText(), content.getKeyboard(), editMessageId);
    }

    public SendMessage getSendMessage(String chatId, String text, ReplyKeyboard replyMarkup, boolean enableMarkdown) {
        var builder = SendMessage.builder();
        var cleanText = maskApostrof(text);
        var message = builder
                .chatId(chatId)
                .text(cleanText)
                .replyMarkup(replyMarkup)
                .build();
        message.enableMarkdown(enableMarkdown);
        message.disableWebPagePreview();
        return message;
    }

    public SendMessage getSendMessage(String chatId, String text, ReplyKeyboard replyMarkup) {
        return getSendMessage(chatId, text, replyMarkup, false);
    }

    public SendMessage getSendMessage(String chatId, String text) {
        return getSendMessage(chatId, text, null);
    }

    public String cleanMarkdown(String input) {
        return input.replaceAll("`", "’").replaceAll("[*_`\\[\\]\\\\/]", "");
    }

    public InlineKeyboardButton getKeyboardButton(String text, String callbackData) {
        return InlineKeyboardButton.builder()
                .text(text)
                .callbackData(callbackData)
                .build();
    }

    public InlineKeyboardButton getURLButton(String text, String url) {
        return InlineKeyboardButton.builder()
                .text(text)
                .url(url)
                .build();
    }


    public SendMessageEvent getAnswerCallbackQuery(String callBackQueryId, String message) {
        if (Objects.isNull(message) || Objects.isNull(callBackQueryId)) return null;
        if (!message.isEmpty()) {
            var answerCallbackQuery = AnswerCallbackQuery.builder()
                    .callbackQueryId(callBackQueryId)
                    .text(message)
                    .build();
            return new SendMessageEvent(this, answerCallbackQuery, ANSWER_CALLBACK_QUERY);
        }
        return null;
    }

    public String maskApostrof(String text) {
        return text.replaceAll("'", "’");
    }

    public List<String> removeDuplicates(List<String> inputList) {
        Set<String> seen = new HashSet<>();
        List<String> resultList = new ArrayList<>();

        for (String item : inputList) {
            if (!seen.contains(item)) {
                seen.add(item);
                resultList.add(item);
            }
        }
        return resultList;
    }
}