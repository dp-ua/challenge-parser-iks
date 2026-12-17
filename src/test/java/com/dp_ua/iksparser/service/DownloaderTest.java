package com.dp_ua.iksparser.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.io.IOException;

import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.Connection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.dp_ua.iksparser.exception.ExceptionType;
import com.dp_ua.iksparser.exception.PageNotAvailableException;
import com.dp_ua.iksparser.exception.ParsingException;

/** The site is never called: {@link Jsoup#connect(String)} is replaced for the time of a test. */
class DownloaderTest {

    private static final String URL = "https://example.com/page";

    private final Downloader downloader = new Downloader();
    private Connection connection;

    @BeforeEach
    void setUp() {
        connection = mock(Connection.class);
    }

    @Test
    void emptyUrl_isParsingException() {
        assertThatThrownBy(() -> downloader.getDocument(""))
                .isInstanceOfSatisfying(ParsingException.class,
                        e -> assertThat(e.getType()).isEqualTo(ExceptionType.EMPTY_URL));
    }

    @Test
    void httpErrorStatus_isPageNotAvailableWithStatusAndUrl() throws Exception {
        when(connection.get()).thenThrow(new HttpStatusException("Not Found", 404, URL));

        try (MockedStatic<Jsoup> jsoup = mockStatic(Jsoup.class)) {
            jsoup.when(() -> Jsoup.connect(URL)).thenReturn(connection);

            assertThatThrownBy(() -> downloader.getDocument(URL))
                    .isInstanceOfSatisfying(PageNotAvailableException.class, e -> {
                        assertThat(e.getStatusCode()).isEqualTo(404);
                        assertThat(e.getUrl()).isEqualTo(URL);
                        assertThat(e.getCause()).isInstanceOf(HttpStatusException.class);
                    });
        }
    }

    @Test
    void networkError_isRuntimeExceptionNotPageNotAvailable() throws Exception {
        when(connection.get()).thenThrow(new IOException("connection reset"));

        try (MockedStatic<Jsoup> jsoup = mockStatic(Jsoup.class)) {
            jsoup.when(() -> Jsoup.connect(URL)).thenReturn(connection);

            assertThatThrownBy(() -> downloader.getDocument(URL))
                    .isExactlyInstanceOf(RuntimeException.class)
                    .hasCauseInstanceOf(IOException.class);
        }
    }

    @Test
    void encodedUrl_isDecodedBeforeTheRequest() throws Throwable {
        var document = mock(Document.class);
        when(connection.get()).thenReturn(document);

        try (MockedStatic<Jsoup> jsoup = mockStatic(Jsoup.class)) {
            jsoup.when(() -> Jsoup.connect("https://example.com/a b")).thenReturn(connection);

            assertThat(downloader.getDocument("https://example.com/a%20b")).isSameAs(document);
        }
    }
}
