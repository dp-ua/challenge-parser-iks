package com.dp_ua.iksparser.bot.abilities.competition;

import com.dp_ua.iksparser.dba.dto.CompetitionFilter;

/**
 * Filters and the shown page of the competitions list of one chat.
 */
public record CompetitionListState(CompetitionFilter filter, int page) {

    public static final CompetitionListState INITIAL = new CompetitionListState(CompetitionFilter.NONE, 0);
}
