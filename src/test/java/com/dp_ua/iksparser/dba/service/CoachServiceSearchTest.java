package com.dp_ua.iksparser.dba.service;

import static com.dp_ua.iksparser.testdata.CoachTestUtils.coach;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import com.dp_ua.iksparser.dba.dto.CoachDto;
import com.dp_ua.iksparser.dba.entity.CoachEntity;

/** The coach name search against a real (H2) database: wildcards typed by the user must not leak into LIKE. */
@DataJpaTest
@Import(CoachService.class)
class CoachServiceSearchTest {

    private static final int PAGE_SIZE = 10;

    @Autowired
    private CoachService service;

    @BeforeEach
    void setUp() {
        save("Petrenko Ivan");
        save("Petrov Oleg");
        save("Fitness 50% Club");
        save("Fitness 50 Club");
        save("Under_score Gym");
        save("UnderXscore Gym");
    }

    private void save(String name) {
        service.save(coach(name));
    }

    private java.util.List<String> search(String text) {
        return service.getByNamePartialMatch(text, 0, PAGE_SIZE).getContent().stream().map(CoachDto::getName).toList();
    }

    @Test
    void searchIsCaseInsensitiveAndFindsPartOfName() {
        assertThat(search("PETR")).containsExactlyInAnyOrder("Petrenko Ivan", "Petrov Oleg");
    }

    @Test
    void emptyText_findsEveryone() {
        assertThat(search("")).hasSize(6);
    }

    @Test
    @DisplayName("a typed % matches only a literal percent sign")
    void percentIsLiteral() {
        assertThat(search("50%")).containsExactly("Fitness 50% Club");
    }

    @Test
    @DisplayName("a typed _ matches only a literal underscore")
    void underscoreIsLiteral() {
        assertThat(search("r_s")).containsExactly("Under_score Gym");
    }

    @Test
    void unknownText_findsNobody() {
        assertThat(search("zzz")).isEmpty();
    }
}
