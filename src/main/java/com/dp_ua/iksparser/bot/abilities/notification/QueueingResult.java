package com.dp_ua.iksparser.bot.abilities.notification;

/**
 * Outcome of putting the participations of one update into the notification queue.
 *
 * @param participantsWithSubscribers participants that have at least one subscriber and were queued
 * @param notifications               queue records created
 */
public record QueueingResult(int participantsWithSubscribers, int notifications) {
}
