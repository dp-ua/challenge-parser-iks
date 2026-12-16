package com.dp_ua.iksparser.exeption;

/** Telegram refused a message because the user blocked the bot: sending it again is pointless. */
public class UserBlockedBotException extends RuntimeException {
    public UserBlockedBotException(String message) {
        super(message);
    }
}
