/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.json;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Odpowiedź fałszywej usługi ArcGIS: kod 200 i treść GeoJSON; zamyka wymianę.
 *
 * <p>Wymagania: NFR-40</p>
 *
 * @since 0.1.0
 */
public final class JsonReply implements HttpHandler {

    /**
     * Treść odpowiedzi.
     */
    private final String body;

    /**
     * Odpowiedź z treścią.
     *
     * @param body Treść JSON
     */
    public JsonReply(final String body) {
        this.body = body;
    }

    @Override
    public void handle(final HttpExchange exchange) throws IOException {
        final byte[] bytes = this.body.getBytes(StandardCharsets.UTF_8);
        try (exchange) {
            exchange.getResponseHeaders().add("Content-Type", "application/geo+json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }
}
