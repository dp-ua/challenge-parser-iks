package com.dp_ua.iksparser.dba;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * The migrations are PostgreSQL scripts and are not executed on H2 in tests, so the only thing checked here is that
 * the files cannot be mislabeled: Flyway ignores a file with a wrong name and fails on a hole only at start in prod.
 */
class MigrationFilesTest {

    private static final String MIGRATION_PATTERN = "classpath:db/migration/*";
    private static final Pattern MIGRATION_NAME = Pattern.compile("V(\\d+)__[a-z0-9_]+\\.sql");

    @Test
    @DisplayName("every file in db/migration is named V<N>__<description>.sql")
    void everyFileHasAMigrationName() throws IOException {
        var names = migrationFileNames();

        assertThat(names).isNotEmpty().allMatch(name -> MIGRATION_NAME.matcher(name).matches());
    }

    @Test
    @DisplayName("versions go 1, 2, 3 ... without holes and repeats")
    void versionsAreConsecutiveFromOne() throws IOException {
        var versions = Arrays.stream(migrationFileNames())
                .map(MIGRATION_NAME::matcher)
                .filter(java.util.regex.Matcher::matches)
                .mapToInt(matcher -> Integer.parseInt(matcher.group(1)))
                .sorted()
                .toArray();

        assertThat(versions).containsExactly(IntStream.rangeClosed(1, versions.length).toArray());
    }

    private static String[] migrationFileNames() throws IOException {
        var resources = new PathMatchingResourcePatternResolver().getResources(MIGRATION_PATTERN);
        return Arrays.stream(resources).map(resource -> resource.getFilename()).toArray(String[]::new);
    }
}
