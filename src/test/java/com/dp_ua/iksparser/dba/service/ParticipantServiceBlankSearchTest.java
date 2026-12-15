package com.dp_ua.iksparser.dba.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import com.dp_ua.iksparser.dba.entity.ParticipantEntity;
import com.dp_ua.iksparser.dba.repo.ParticipantRepo;
import com.dp_ua.iksparser.service.PageableService;
import com.dp_ua.iksparser.service.SqlPreprocessorService;

/** The repository paging query uses a PostgreSQL collation, so the "no search" branch is checked with a mock. */
class ParticipantServiceBlankSearchTest {

    private static final PageRequest FIRST_PAGE = PageRequest.of(0, 2);

    private ParticipantRepo repo;
    private ParticipantService service;

    @BeforeEach
    void setUp() {
        repo = mock(ParticipantRepo.class);
        when(repo.findAll(FIRST_PAGE)).thenReturn(new PageImpl<>(List.of(new ParticipantEntity())));
        service = new ParticipantService(repo, new SqlPreprocessorService(), new PageableService());
    }

    @Test
    @DisplayName("blank, empty or missing search parts list everyone through the repository paging query")
    void withoutUsableParts_listsEveryone() {
        service.findAllBySurnameAndNameParts(List.of(" "), 0, 2);
        service.findAllBySurnameAndNameParts(List.of(), 0, 2);
        service.findAllBySurnameAndNameParts(null, 0, 2);

        verify(repo, org.mockito.Mockito.times(3)).findAll(FIRST_PAGE);
        verify(repo, never()).findAll(any(Specification.class));
    }

    @Test
    void withoutUsableParts_returnsTheRepositoryPage() {
        assertThat(service.findAllBySurnameAndNameParts(null, 0, 2).getContent()).hasSize(1);
    }
}
