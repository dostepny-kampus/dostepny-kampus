/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.json;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;

/**
 * Odpowiedź fałszywej usługi ArcGIS z samym kodem HTTP, bez treści; zamyka wymianę.
 *
 * <p>Wymagania: NFR-40</p>
 *
 * @since 0.1.0
 */
public final class StatusReply implements HttpHandler {

    /**
     * Kod odpowiedzi.
     */
    private final int code;

    /**
     * Odpowiedź z kodem.
     *
     * @param code Kod HTTP
     */
    public StatusReply(final int code) {
        this.code = code;
    }

    @Override
    public void handle(final HttpExchange exchange) throws IOException {
        try (exchange) {
            exchange.sendResponseHeaders(this.code, -1);
        }
    }
}
