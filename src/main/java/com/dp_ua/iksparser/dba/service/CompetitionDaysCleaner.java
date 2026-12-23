package com.dp_ua.iksparser.dba.service;

import java.util.List;
import java.util.Objects;

import org.springframework.util.CollectionUtils;
import org.springframework.stereotype.Component;

import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.entity.DomainElement;
import com.dp_ua.iksparser.dba.repo.NotificationQueueRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Removes the days of a competition together with everything below them (events, heats, heat lines).
 */
@Slf4j
@Component
@Transactional
@RequiredArgsConstructor
public class CompetitionDaysCleaner {

    private final NotificationQueueRepository notifications;

    /**
     * Deletes every day of the competition. The notification queue refers to heat lines by a foreign key, so all
     * notifications of the deleted lines (also the sent ones: they describe data that no longer exists) go first.
     * The order matters: the days are removed from the collection only after the notifications are gone, because
     * the removal of orphans is written to the database by the next flush.
     */
    public void removeAllDays(CompetitionEntity competition) {
        if (CollectionUtils.isEmpty(competition.getDays())) {
            return;
        }
        List<Long> dayIds = competition.getDays().stream()
                .map(DomainElement::getId)
                .filter(Objects::nonNull)
                .toList();
        var deleted = dayIds.isEmpty() ? 0 : notifications.deleteByDayIds(dayIds);
        log.info("[{}] Removing {} days of the competition, deleted notifications: {}",
                competition.getId(), competition.getDays().size(), deleted);
        competition.getDays().clear();
    }
}
