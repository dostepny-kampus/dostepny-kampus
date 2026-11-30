/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.json;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;

/**
 * Fałszywa usługa ArcGIS FeatureServer dla testów czytników warstw: trasy według ścieżki
 * zapytania, np. {@code /FeatureServer/2/query}, uruchamiane na losowym porcie localhost.
 *
 * <p>Wymagania: NFR-40</p>
 *
 * @since 0.1.0
 */
public final class FakeFeatureServer {

    /**
     * Obsługa według ścieżki zapytania.
     */
    private final Map<String, HttpHandler> routes;

    /**
     * Usługa z jedną warstwą pod {@code /FeatureServer/<layer>/query}.
     *
     * @param layer Numer warstwy
     * @param handler Obsługa zapytań warstwy
     */
    public FakeFeatureServer(final int layer, final HttpHandler handler) {
        this(Map.of(String.format("/FeatureServer/%d/query", layer), handler));
    }

    /**
     * Usługa z podanymi trasami.
     *
     * @param routes Obsługa według ścieżki zapytania
     */
    public FakeFeatureServer(final Map<String, HttpHandler> routes) {
        this.routes = routes;
    }

    /**
     * Uruchamia usługę; działa do zamknięcia zwróconego serwera.
     *
     * @return Działający serwer
     * @throws IOException Gdy port nie jest dostępny
     */
    public RunningFeatureServer start() throws IOException {
        final HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        this.routes.forEach(server::createContext);
        server.start();
        return new RunningFeatureServer(server);
    }
}
