package com.vitor.history;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Handles {@code GET /authors/{name}/history}. */
public class AuthorHistoryController implements HttpHandler {

    private static final Pattern PATH = Pattern.compile("^/authors/([^/]*)/history/?$");

    private final AuthorHistoryService service;
    private final ObjectMapper mapper = new ObjectMapper();

    public AuthorHistoryController(AuthorHistoryService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            Matcher matcher = PATH.matcher(exchange.getRequestURI().getRawPath());
            if (!matcher.matches()) {
                send(exchange, 404, Map.of("error", "Not found"));
                return;
            }
            if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "GET");
                send(exchange, 405, Map.of("error", "Method not allowed"));
                return;
            }
            String author = URLDecoder.decode(matcher.group(1), StandardCharsets.UTF_8);
            if (author.isBlank()) {
                send(exchange, 400, Map.of("error", "Author name is required"));
                return;
            }
            try {
                send(exchange, 200, service.getAuthorHistory(author));
            } catch (UpstreamException e) {
                send(exchange, 502, Map.of("error", "Upstream service failure"));
            }
        } finally {
            exchange.close();
        }
    }

    private void send(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = mapper.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
