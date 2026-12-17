package com.dp_ua.iksparser.service;

import static com.dp_ua.iksparser.exception.ExceptionType.EMPTY_URL;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

import com.dp_ua.iksparser.exception.PageNotAvailableException;
import com.dp_ua.iksparser.exception.ParsingException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class Downloader {
    public Document getDocument(String url) throws ParsingException {
        log.debug("getDocument: " + url);
        if (url.isEmpty()) throw new ParsingException("Url is empty", EMPTY_URL);
        try {
            String decodedUrl = URLDecoder.decode(url, StandardCharsets.UTF_8);
            return Jsoup.connect(decodedUrl).get();
        } catch (HttpStatusException e) {
            throw new PageNotAvailableException(e.getStatusCode(), e.getUrl(), e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
