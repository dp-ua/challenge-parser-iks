package com.dp_ua.iksparser.service.cron;

import static com.dp_ua.iksparser.dba.entity.CompetitionStatus.C_CANCELED;
import static com.dp_ua.iksparser.dba.entity.CompetitionStatus.C_FINISHED;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.slf4j.event.Level;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.core.Ordered;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.dp_ua.iksparser.SpringApp;
import com.dp_ua.iksparser.bot.abilities.competition.CompetitionFacade;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.dba.service.CompetitionService;
import com.dp_ua.iksparser.exception.ParsingException;
import com.dp_ua.iksparser.service.CompetitionUpdatePolicy;
import com.dp_ua.iksparser.service.CompetitionUpdateQueue;
import com.dp_ua.iksparser.service.UpdateBackoff;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@RequiredArgsConstructor
public class CronCompetitionUpdater implements ApplicationListener<ContextRefreshedEvent>, Ordered {

    private final CompetitionService competitionService;
    private final CompetitionFacade competitionFacade;
    private final CompetitionUpdateQueue updateQueue;
    private final CompetitionUpdatePolicy updatePolicy;
    private final UpdateBackoff backoff;

    private final Set<String> finishedOrCanceledStatuses = Set.of(C_FINISHED.getName(), C_CANCELED.getName());

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        // First start application. Check if competitions in DB and update if not
        long count = competitionService.count();
        if (count == 0) {
            log.info("No competitions in DB");
            update(LocalDate.now().getYear());
        }
    }

    @Scheduled(cron = "0 0 0/1 * * *") // update competitions list every 1 hour
    public void updateCompetitionsList() {
        updateCompetitionsList(LocalDate.now());
    }

    // the site publishes the calendar of the next year in the second half of December
    void updateCompetitionsList(LocalDate now) {
        update(now.getYear());
        if (now.getMonthValue() == 12 && now.getDayOfMonth() >= 20) {
            update(now.getYear() + 1);
        }
    }

    private void update(int year) {
        try {
            competitionFacade.updateCompetitionsList(year);
        } catch (ParsingException e) {
            log.error("Error while updating competitions list", e);
        }
    }

    private int updateCompetitions(String job, List<CompetitionEntity> competitions) {
        var canBeUpdated = competitions.stream()
                .filter(CompetitionEntity::isCanBeUpdated)
                .toList();
        var toUpdate = canBeUpdated.stream()
                .filter(competition -> !updatePolicy.isStale(competition))
                .toList();
        // an empty run says nothing and repeats every few minutes, so it stays out of the INFO log
        Level level = competitions.isEmpty() ? Level.DEBUG : Level.INFO;
        log.atLevel(level).log("[{}] Competitions: {}, no usable url: {}, stale (manual update only): {}, queued for update: {}",
                job, competitions.size(), competitions.size() - canBeUpdated.size(),
                canBeUpdated.size() - toUpdate.size(), toUpdate.size());
        return (int) toUpdate.stream().filter(this::requestCompetitionUpdate).count();
    }

    @Scheduled(cron = "0 0/9 10-23 * * *") // every 9 minutes check not filled events from 10 to 23
    public void checkNotFilledEvents() {
        var today = LocalDate.now();
        var competitions = competitionService.findCompetitionsWithNotFilledEvents().stream()
                .filter(competition -> updatePolicy.isInFrequentWindow(competition, today))
                .toList();
        updateCompetitions("not filled events", competitions);
    }

    @Scheduled(cron = "0 15 6 * * *") // every day at 6:15 update all competition
    @Transactional
    public void updateAllCompetitionsDetails() {
        requestAllUpdates();
    }

    /**
     * The daily job on demand: every competition that is not frozen.
     *
     * @return how many competitions went to the update queue
     */
    @Transactional
    public int requestAllUpdates() {
        var today = LocalDate.now();
        var filledIds = competitionService.findFilledCompetitionIds();
        var all = competitionService.findAllOrderByUpdated();
        var competitions = all.stream()
                .filter(competition -> !updatePolicy.isFrozen(competition, today, filledIds.contains(competition.getId())))
                .toList();
        log.info("[all] Frozen competitions (old and already loaded, manual update only): {}", all.size() - competitions.size());
        return updateCompetitions("all", competitions);
    }

    @Scheduled(cron = "0 0/20 10-23 * * *") // every 20 minutes check closest competitions
    public void updateClosestCompetitionDetails() {
        requestClosestUpdates();
    }

    /**
     * The "closest competitions" job on demand.
     *
     * @return how many competitions went to the update queue
     */
    public int requestClosestUpdates() {
        var date = LocalDate.now();
        var competitions = competitionService.findAllOrderByBeginDateDesc()
                .stream()
                .filter(competition ->
                        !finishedOrCanceledStatuses.contains(competition.getStatus()) && isWithinOneWeekFromBeginDate(competition, date))
                .filter(competition -> updatePolicy.isInFrequentWindow(competition, date))
                .toList();
        return updateCompetitions("closest", competitions);
    }

    /**
     * Queues one competition regardless of the update window, freezing, staleness and backoff: for the admin who
     * wants the data now. Only a competition without a usable page address cannot be updated.
     */
    public ManualUpdateResult requestUpdate(long competitionId) {
        var competition = competitionService.findById(competitionId);
        if (Objects.isNull(competition)) {
            return ManualUpdateResult.NOT_FOUND;
        }
        if (!competition.isCanBeUpdated()) {
            return ManualUpdateResult.NO_USABLE_URL;
        }
        return updateQueue.requestUpdate(competitionId) ? ManualUpdateResult.QUEUED : ManualUpdateResult.ALREADY_QUEUED;
    }

    public enum ManualUpdateResult {
        QUEUED, ALREADY_QUEUED, NOT_FOUND, NO_USABLE_URL
    }

    private boolean isWithinOneWeekFromBeginDate(CompetitionEntity competition, LocalDate date) {
        var beginDate = competitionService.getParsedDate(competition.getBeginDate());
        var oneWeekFromNow = date.plusWeeks(1);

        return !beginDate.isAfter(oneWeekFromNow);
    }

    private boolean requestCompetitionUpdate(CompetitionEntity competition) {
        if (competition.isURLEmpty()) {
            log.debug("Can't update. Competition URL is empty, id: {}", competition.getId());
            return false;
        }
        if (competition.isUrlNotValid()) {
            log.warn("Can't update. Competition URL is not valid, id: {}", competition.getId());
            return false;
        }
        if (backoff.isInBackoff(competition.getId())) {
            log.debug("[{}] Skip scheduled update, backoff after {} failures",
                    competition.getId(), backoff.failures(competition.getId()));
            return false;
        }
        return updateQueue.requestUpdate(competition.getId());
    }

    @Override
    public int getOrder() {
        return SpringApp.ORDER_FOR_COMPETITION_UPDATER;
    }

}
