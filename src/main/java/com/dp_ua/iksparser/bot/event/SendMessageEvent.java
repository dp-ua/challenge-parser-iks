package com.dp_ua.iksparser.bot.event;

import java.util.concurrent.CompletableFuture;

import org.springframework.context.ApplicationEvent;

import lombok.Getter;

@Getter
public class SendMessageEvent extends ApplicationEvent {
    private final Object message;
    private final MsgType msgType;
    /**
     * Completed by the sender when Telegram accepted the request, or completed exceptionally when it did not.
     * Null for requests nobody waits for.
     */
    private final CompletableFuture<Void> delivery;

    public SendMessageEvent(Object source, Object message, MsgType msgType) {
        this(source, message, msgType, null);
    }

    public SendMessageEvent(Object source, Object message, MsgType msgType, CompletableFuture<Void> delivery) {
        super(source);
        this.message = message;
        this.msgType = msgType;
        this.delivery = delivery;
    }

    public enum MsgType {
        SEND_MESSAGE, CHAT_ACTION, EDIT_MESSAGE, ANSWER_CALLBACK_QUERY,
        DELETE_MESSAGE, SET_MY_COMMANDS,
    }
}
