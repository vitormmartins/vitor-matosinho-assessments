package com.vitor.history;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthorHistoryServiceTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Map<String, String> responses = new HashMap<>();
    private final List<String> requested = new ArrayList<>();
    private final AuthorHistoryService service = new AuthorHistoryService(uri -> {
        requested.add(uri.toString());
        String body = responses.get(uri.toString());
        if (body == null) {
            throw new UpstreamException("no stub for " + uri);
        }
        try {
            return MAPPER.readTree(body);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    });

    private void user(String author, String dataJson) {
        responses.put(AuthorHistoryService.USERS_URL + author, "{\"data\":" + dataJson + "}");
    }

    private void articles(String author, int page, int totalPages, String dataJson) {
        responses.put(AuthorHistoryService.ARTICLES_URL + author + "&page=" + page,
                "{\"page\":" + page + ",\"total_pages\":" + totalPages + ",\"data\":" + dataJson + "}");
    }

    @Test
    void aboutIsFirstThenTitles() {
        user("bob", "[{\"about\":\"I am Bob\"}]");
        articles("bob", 1, 1, "[{\"title\":\"A\"},{\"title\":\"B\"}]");
        assertEquals(List.of("I am Bob", "A", "B"), service.getAuthorHistory("bob"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"[{\"about\":null}]", "[{\"about\":\"\"}]", "[{\"about\":\"  \"}]", "[{}]", "[]"})
    void emptyAboutIsNotStored(String userData) {
        user("bob", userData);
        articles("bob", 1, 1, "[{\"title\":\"A\"}]");
        assertEquals(List.of("A"), service.getAuthorHistory("bob"));
    }

    @Test
    void fallsBackToStoryTitleAndSkipsRecordsWithoutAnyTitle() {
        user("bob", "[]");
        articles("bob", 1, 1, "[{\"title\":\"T\",\"story_title\":\"S\"},"
                + "{\"title\":null,\"story_title\":\"S2\"},"
                + "{\"title\":\"\",\"story_title\":\"S3\"},"
                + "{\"title\":null,\"story_title\":null},"
                + "{\"title\":\" \",\"story_title\":\"\"},{}]");
        assertEquals(List.of("T", "S2", "S3"), service.getAuthorHistory("bob"));
    }

    @Test
    void fetchesAllPagesInOrder() {
        user("bob", "[{\"about\":\"me\"}]");
        articles("bob", 1, 3, "[{\"title\":\"A\"}]");
        articles("bob", 2, 3, "[{\"title\":\"B\"}]");
        articles("bob", 3, 3, "[{\"title\":\"C\"}]");
        assertEquals(List.of("me", "A", "B", "C"), service.getAuthorHistory("bob"));
        assertEquals(List.of(
                AuthorHistoryService.USERS_URL + "bob",
                AuthorHistoryService.ARTICLES_URL + "bob&page=1",
                AuthorHistoryService.ARTICLES_URL + "bob&page=2",
                AuthorHistoryService.ARTICLES_URL + "bob&page=3"), requested);
    }

    @Test
    void noArticlesReturnsOnlyAbout() {
        user("bob", "[{\"about\":\"me\"}]");
        articles("bob", 1, 0, "[]");
        assertEquals(List.of("me"), service.getAuthorHistory("bob"));
    }

    @Test
    void authorNameIsUrlEncoded() {
        user("a+b%26c", "[]");
        articles("a+b%26c", 1, 1, "[{\"title\":\"X\"}]");
        assertEquals(List.of("X"), service.getAuthorHistory("a b&c"));
    }

    @Test
    void upstreamFailurePropagates() {
        assertThrows(UpstreamException.class, () -> service.getAuthorHistory("missing"));
    }
}
