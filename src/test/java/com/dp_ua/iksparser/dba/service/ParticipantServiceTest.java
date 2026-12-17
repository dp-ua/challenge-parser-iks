package com.dp_ua.iksparser.dba.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import static com.dp_ua.iksparser.testdata.ParticipantTestUtils.participant;
import com.dp_ua.iksparser.dba.dto.ParticipantDto;
import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.repo.ParticipantRepo;
import com.dp_ua.iksparser.service.PageableService;
import com.dp_ua.iksparser.service.SqlPreprocessorService;

@DataJpaTest
@DisplayName("ParticipantService Tests")
class ParticipantServiceTest {

    @Autowired
    private ParticipantService service;

    @BeforeEach
    void setUp() {
        // Arrange - prepare test data
        service.save(participant("Kolya", "Targetov"));
        service.save(participant("Vasya", "Kotargetanov"));
        service.save(participant("Vasya", "Uraganov"));
    }

    @Test
    @DisplayName("Should find all participants")
    void shouldFindAll() {
        // Act
        var all = service.findAll();

        // Assert
        assertEquals(3, all.spliterator().getExactSizeIfKnown());
    }

    @Test
    @DisplayName("Should find one participant by name only")
    void shouldFindOneParticipantByNameOnly() {
        // Act
        var found = service.findAllBySurnameAndNameParts(List.of("Kolya"));

        // Assert
        assertThat(found).containsExactly(participant("Kolya", "Targetov"));
    }

    @Test
    @DisplayName("Should find one participant by name and surname")
    void shouldFindOneParticipantByNameAndSurname() {
        // Act
        var found = service.findAllBySurnameAndNameParts(List.of("Kolya", "Targetov"));

        // Assert
        assertThat(found).containsExactly(participant("Kolya", "Targetov"));
    }

    @Test
    @DisplayName("Should find one participant by name and part of surname")
    void shouldFindOneParticipantByNameAndPartOfSurname() {
        // Act
        var found = service.findAllBySurnameAndNameParts(List.of("vasya", "target"));

        // Assert
        assertThat(found).containsExactly(participant("Vasya", "Kotargetanov"));
    }

    @Test
    @DisplayName("Should find two participants by name")
    void shouldFindTwoParticipantsByName() {
        // Act
        var found = service.findAllBySurnameAndNameParts(List.of("Vasya"));

        // Assert
        assertThat(found).containsExactlyInAnyOrder(participant("Vasya", "Kotargetanov"), participant("Vasya", "Uraganov"));
    }

    @Test
    @DisplayName("Should find two participants by part of surname")
    void shouldFindTwoParticipantsByPartOfSurname() {
        // Act
        var found = service.findAllBySurnameAndNameParts(List.of("target"));

        // Assert
        assertEquals(2, found.size(), "Should find two participants with 'target' in surname");
    }

    @Test
    @DisplayName("Should handle case-insensitive search")
    void shouldHandleCaseInsensitiveSearch() {
        // Act
        var foundLowerCase = service.findAllBySurnameAndNameParts(List.of("kolya"));
        var foundUpperCase = service.findAllBySurnameAndNameParts(List.of("KOLYA"));
        var foundMixedCase = service.findAllBySurnameAndNameParts(List.of("KoLyA"));

        // Assert
        var kolya = participant("Kolya", "Targetov");
        assertThat(foundLowerCase).containsExactly(kolya);
        assertThat(foundUpperCase).containsExactly(kolya);
        assertThat(foundMixedCase).containsExactly(kolya);
    }

    @Test
    @DisplayName("Should return empty list when no match found")
    void shouldReturnEmptyListWhenNoMatchFound() {
        // Act
        var found = service.findAllBySurnameAndNameParts(List.of("NonExistent"));

        // Assert
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("Should find participant by partial match in both name and surname")
    void shouldFindByPartialMatchInBothNameAndSurname() {
        // Act
        var found = service.findAllBySurnameAndNameParts(List.of("vas", "urag"));

        // Assert
        assertThat(found).containsExactly(participant("Vasya", "Uraganov"));
    }

    @Test
    @DisplayName("a typed % or _ matches only the literal character")
    void wildcardsAreLiteral() {
        var percent = service.save(participant("Fit100%", "Gym"));
        var underscore = service.save(participant("Dot_Dot", "Gym"));
        service.save(participant("Fit100", "Gym"));
        service.save(participant("DotXDot", "Gym"));

        assertThat(service.findAllBySurnameAndNameParts(List.of("100%"), 0, 10).getContent()).containsExactly(percent);
        assertThat(service.findAllBySurnameAndNameParts(List.of("t_d"), 0, 10).getContent()).containsExactly(underscore);
    }

    @Test
    @DisplayName("the page is sorted in Ukrainian alphabetical order: surname, then name")
    void pageIsSortedWithUkrainianCollation() {
        var yakovenko = service.save(participant("Олег", "Яковенко"));
        var ivanenko = service.save(participant("Олег", "Іваненко"));
        var bilyiOleh = service.save(participant("Олег", "Білий"));

        var oleh = service.findAllBySurnameAndNameParts(List.of("Олег"), 0, 2);
        var olehNext = service.findAllBySurnameAndNameParts(List.of("Олег"), 1, 2);
        assertThat(oleh.getContent()).containsExactly(bilyiOleh, ivanenko);
        assertThat(olehNext.getContent()).containsExactly(yakovenko);
        assertThat(oleh.getTotalElements()).isEqualTo(3);
    }

    @Test
    void findParticipant_bySurnameNameAndBorn() {
        var born = service.save(participant("Ivan", "Petrenko", "2005"));
        service.save(participant("Ivan", "Petrenko", "2006"));

        assertThat(service.findParticipant("Petrenko", "Ivan", "2005")).isEqualTo(born);
    }

    @Test
    void findParticipant_unknown_isNull() {
        assertThat(service.findParticipant("Nobody", "Here", "1999")).isNull();
    }

    @Test
    @DisplayName("two stored participants with the same data: the first one is used")
    void findParticipant_duplicates_returnsOne() {
        service.save(participant("Ulya", "Boolya", "2000"));
        service.save(participant("Ulya", "Boolya", "2000"));

        assertThat(service.findParticipant("Boolya", "Ulya", "2000")).isNotNull();
    }

    @Test
    void toDto_copiesEveryField() {
        var saved = participant("Ivan", "Petrenko", "2005", "Kyiv", "Dynamo", "https://example.com/p/9");
        saved.setId(9L);

        var expected = new ParticipantDto();
        expected.setId(9L);
        expected.setSurname("Petrenko");
        expected.setName("Ivan");
        expected.setTeam("Dynamo");
        expected.setRegion("Kyiv");
        expected.setBorn("2005");
        expected.setUrl("https://example.com/p/9");

        assertThat(service.toDTO(saved)).isEqualTo(expected);
    }

    @Test
    void countFindByIdAndDelete() {
        var saved = service.save(participant("Ivan", "Petrenko", "2005"));

        assertThat(service.getCount()).isEqualTo(4);
        assertThat(service.findById(saved.getId())).contains(saved);

        service.delete(saved);

        assertThat(service.getCount()).isEqualTo(3);
        assertThat(service.findById(saved.getId())).isEmpty();
    }

    @TestConfiguration
    static class ParticipantServiceTestContextConfiguration {

        @Bean
        public SqlPreprocessorService sqlPreprocessorService() {
            return new SqlPreprocessorService();
        }

        @Bean
        public ParticipantService participantService(ParticipantRepo participantRepo,
                                                     SqlPreprocessorService sqlPreprocessorService,
                                                     PageableService pageableService) {
            return new ParticipantService(participantRepo, sqlPreprocessorService, pageableService);
        }

        @Bean
        public PageableService pageableService() {
            return new PageableService();
        }

    }

}
