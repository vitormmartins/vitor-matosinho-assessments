package com.vitor.history;

import com.fasterxml.jackson.databind.JsonNode;

import java.net.URI;

public interface JsonFetcher {

    /** Performs a GET and returns the parsed JSON body; throws {@link UpstreamException} on any failure. */
    JsonNode get(URI uri);
}
