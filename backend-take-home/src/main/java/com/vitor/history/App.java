package com.vitor.history;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;

public class App {

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new AuthorHistoryController(new AuthorHistoryService(new HttpJsonFetcher())));
        server.start();
        System.out.println("Listening on http://localhost:" + port + "/authors/{name}/history");
    }
}
