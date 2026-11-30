/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.json;

import com.sun.net.httpserver.HttpServer;

/**
 * Działająca fałszywa usługa ArcGIS z {@link FakeFeatureServer#start()}; zamknięcie zatrzymuje
 * serwer.
 *
 * <p>Wymagania: NFR-40</p>
 *
 * @since 0.1.0
 */
public final class RunningFeatureServer implements AutoCloseable {

    /**
     * Uruchomiony serwer HTTP.
     */
    private final HttpServer server;

    RunningFeatureServer(final HttpServer server) {
        this.server = server;
    }

    /**
     * Adres serwera bez ścieżki, np. {@code http://localhost:1234}.
     *
     * @return Adres serwera
     */
    public String root() {
        return String.format("http://localhost:%d", this.server.getAddress().getPort());
    }

    /**
     * Adres usługi {@code /FeatureServer} na tym serwerze.
     *
     * @return Adres usługi
     */
    public String service() {
        return this.root().concat("/FeatureServer");
    }

    @Override
    public void close() {
        this.server.stop(0);
    }
}
