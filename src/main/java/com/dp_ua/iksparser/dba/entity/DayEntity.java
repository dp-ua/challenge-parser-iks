package com.dp_ua.iksparser.dba.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Getter
@Setter
@Slf4j
@Entity
public class DayEntity extends DomainElement {

    private String date;
    private String dateId;
    private String dayName;
    private String dayNameEn;
    @ManyToOne
    @JoinColumn(name = "competition_id")
    private CompetitionEntity competition;
    @OneToMany(mappedBy = "day", cascade = CascadeType.ALL)
    private List<EventEntity> events;

    public DayEntity() {
        events = new ArrayList<>();
    }

    public DayEntity(String date, String dateId, String dayName, String dayNameEn) {
        this.date = date;
        this.dateId = dateId;
        this.dayName = dayName;
        this.dayNameEn = dayNameEn;
        events = new ArrayList<>();
    }

    public void addEvent(EventEntity event) {
        events.add(event);
    }

    /**
     * The day is identified by {@code dateId}: it is the anchor of the day on the page and the id of its block with the
     * events, so it is unique within a competition page. The labels may be corrected by the organizer.
     */
    public boolean isTheSame(DayEntity day) {
        return Objects.equals(dateId, day.getDateId());
    }

    public boolean hasSameLabels(DayEntity day) {
        return Objects.equals(date, day.getDate()) &&
                Objects.equals(dayName, day.getDayName()) &&
                Objects.equals(dayNameEn, day.getDayNameEn());
    }

    public void updateLabels(DayEntity day) {
        this.date = day.getDate();
        this.dayName = day.getDayName();
        this.dayNameEn = day.getDayNameEn();
    }

    @Override
    public String toString() {
        return "DayEntity{" +
                "date='" + date + '\'' +
                ", dateId='" + dateId + '\'' +
                ", dayName='" + dayName + '\'' +
                ", dayNameEn='" + dayNameEn + '\'' +
                '}';
    }

    public boolean isNeedToUpdate() {
        if (events.isEmpty()) {
            return true;
        }
        return events.stream().anyMatch(EventEntity::isNeedToUpdate);
    }

}
