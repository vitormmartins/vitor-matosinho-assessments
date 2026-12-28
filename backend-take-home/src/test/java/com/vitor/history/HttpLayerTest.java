package com.vitor.history;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HttpLayerTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final HttpClient client = HttpClient.newHttpClient();
    private HttpServer server;
    private String base;

    // Fake service driven by the author name so each controller path can be exercised.
    private final AuthorHistoryService service = new AuthorHistoryService(uri -> {
        throw new UpstreamException("unused");
    }) {
        @Override
        public List<String> getAuthorHistory(String author) {
            if (author.equals("down")) {
                throw new UpstreamException("boom");
            }
            return List.of("hello " + author);
        }
    };

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", new AuthorHistoryController(service));
        server.start();
        base = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private HttpResponse<String> call(String method, String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + path))
                .method(method, HttpRequest.BodyPublishers.noBody()).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void getReturnsHistoryAsJson() throws Exception {
        HttpResponse<String> response = call("GET", "/authors/my%20name/history");
        assertEquals(200, response.statusCode());
        assertEquals(List.of("hello my name"), MAPPER.readValue(response.body(), List.class));
    }

    @Test
    void blankAuthorIs400() throws Exception {
        assertEquals(400, call("GET", "/authors/%20/history").statusCode());
    }

    @Test
    void nonGetIs405() throws Exception {
        assertEquals(405, call("POST", "/authors/bob/history").statusCode());
    }

    @Test
    void unknownPathIs404() throws Exception {
        assertEquals(404, call("GET", "/nope").statusCode());
    }

    @Test
    void upstreamFailureIs502() throws Exception {
        assertEquals(502, call("GET", "/authors/down/history").statusCode());
    }

    @Test
    void fetcherRejectsNonOkStatus() throws Exception {
        server.createContext("/stub", exchange -> {
            exchange.sendResponseHeaders(500, -1);
            exchange.close();
        });
        assertThrows(UpstreamException.class, () -> new HttpJsonFetcher().get(URI.create(base + "/stub")));
    }
}
