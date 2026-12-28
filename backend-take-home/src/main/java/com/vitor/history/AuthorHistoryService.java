package com.vitor.history;

import com.fasterxml.jackson.databind.JsonNode;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class AuthorHistoryService {

    static final String USERS_URL = "https://jsonmock.hackerrank.com/api/article_users?username=";
    static final String ARTICLES_URL = "https://jsonmock.hackerrank.com/api/articles?author=";

    private final JsonFetcher fetcher;

    public AuthorHistoryService(JsonFetcher fetcher) {
        this.fetcher = fetcher;
    }

    public List<String> getAuthorHistory(String author) {
        List<String> history = new ArrayList<>();
        String encoded = URLEncoder.encode(author, StandardCharsets.UTF_8);

        JsonNode users = fetcher.get(URI.create(USERS_URL + encoded)).path("data");
        if (users.isArray() && !users.isEmpty()) {
            String about = text(users.get(0), "about");
            if (about != null) {
                history.add(about);
            }
        }

        int totalPages = 1;
        for (int page = 1; page <= totalPages; page++) {
            JsonNode response = fetcher.get(URI.create(ARTICLES_URL + encoded + "&page=" + page));
            totalPages = response.path("total_pages").asInt(0);
            for (JsonNode article : response.path("data")) {
                String title = text(article, "title");
                if (title == null) {
                    title = text(article, "story_title");
                }
                if (title != null) {
                    history.add(title);
                }
            }
        }
        return history;
    }

    /** Returns the field as text, or null when missing, null or blank. */
    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isTextual() || value.asText().isBlank()) {
            return null;
        }
        return value.asText();
    }
}
