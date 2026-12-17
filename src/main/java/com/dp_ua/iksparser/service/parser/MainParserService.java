package com.dp_ua.iksparser.service.parser;

import com.dp_ua.iksparser.dba.entity.CompetitionEntity;
import com.dp_ua.iksparser.exception.ParsingException;

import java.util.List;

public interface MainParserService {
    List<CompetitionEntity> parseCompetitions(int year) throws ParsingException;
}
