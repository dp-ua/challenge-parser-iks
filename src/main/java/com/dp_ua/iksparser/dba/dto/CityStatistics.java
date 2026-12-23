package com.dp_ua.iksparser.dba.dto;

/**
 * How many competitions a city has and how many of them have loaded days.
 */
public record CityStatistics(String city, long total, long filled) {
}
