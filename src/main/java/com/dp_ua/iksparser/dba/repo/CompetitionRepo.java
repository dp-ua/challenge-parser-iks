package com.dp_ua.iksparser.dba.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import com.dp_ua.iksparser.dba.dto.CityStatistics;
import com.dp_ua.iksparser.dba.entity.CompetitionEntity;

@Repository
public interface CompetitionRepo extends CrudRepository<CompetitionEntity, Long> {
    CompetitionEntity findByName(String name);

    List<CompetitionEntity> findByNameAndBeginDateAndEndDate(String name, String beginDate, String endDate);

    List<CompetitionEntity> findAllByOrderByUpdated();

    @Override
    @NonNull
    List<CompetitionEntity> findAll();

    void flush();

    @Query("SELECT c FROM CompetitionEntity c " +
            "JOIN c.days d " +
            "JOIN d.events e " +
            "JOIN e.heats h " +
            "JOIN h.heatLines hl " +
            "WHERE hl.participant.id = :id " +
            "GROUP BY c.id " +
            "ORDER BY c.updated DESC")
    Page<CompetitionEntity> findCompetitionsByParticipant(@Param("id") Long participantId, Pageable pageRequest);

    @Query("SELECT c.beginDate FROM CompetitionEntity c")
    List<String> findAllBeginDates();

    @Query("SELECT DISTINCT d.competition FROM EventEntity e JOIN e.day d " +
            "WHERE (e.startListUrl IS NULL OR e.startListUrl = '') " +
            "AND (e.resultUrl IS NULL OR e.resultUrl = '')")
    List<CompetitionEntity> findAllWithNotFilledEvents();

    @Query("SELECT new com.dp_ua.iksparser.dba.dto.CityStatistics(c.city, COUNT(DISTINCT c.id), "
            + "COUNT(DISTINCT CASE WHEN d.id IS NOT NULL THEN c.id END)) "
            + "FROM CompetitionEntity c LEFT JOIN c.days d "
            + "WHERE c.city IS NOT NULL AND c.city <> '' GROUP BY c.city")
    List<CityStatistics> findCityStatistics();

    @Query("SELECT c.id FROM CompetitionEntity c WHERE c.days IS NOT EMPTY")
    List<Long> findAllFilledIds();

    @Query("SELECT c FROM CompetitionEntity c WHERE c.days IS NOT EMPTY")
    List<CompetitionEntity> findAllWithFilledDays();

    @Query("SELECT c FROM HeatLineEntity hl " +
            "JOIN hl.heat h " +
            "JOIN h.event e " +
            "JOIN e.day d " +
            "JOIN d.competition c " +
            "WHERE hl.id = :id")
    Optional<CompetitionEntity> findCompetitionByHeatLine(Long id);
}

