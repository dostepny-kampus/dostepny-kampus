/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.json;

import java.io.IOException;
import java.util.function.BiFunction;

/**
 * Warstwa wymyślonej usługi ArcGIS z obiektami GeoJSON, których identyfikator stoi w polu
 * o nazwie podanej przy tworzeniu warstwy.
 *
 * @since 0.1.0
 */
public final class FeatureLayer {

    /**
     * Numer warstwy w usłudze.
     */
    private final int number;

    /**
     * Nazwa pola z identyfikatorem obiektu.
     */
    private final String key;

    /**
     * Warstwa o numerze z identyfikatorem obiektu w polu.
     *
     * @param number Numer warstwy w usłudze
     * @param key Nazwa pola z identyfikatorem obiektu, np. GlobalID albo FID
     */
    public FeatureLayer(final int number, final String key) {
        this.number = number;
        this.key = key;
    }

    /**
     * Obiekt warstwy jako JSON.
     *
     * @param id Identyfikator jako wartość JSON, np. {@code "\"A\""}, {@code 7} albo {@code null}
     * @param type Typ geometrii GeoJSON
     * @param coordinates Współrzędne geometrii jako tablica JSON
     * @return Obiekt z geometrią i polem identyfikatora
     */
    public String feature(final String id, final String type, final String coordinates) {
        return String.format(
            "{\"geometry\":{\"type\":\"%s\",\"coordinates\":%s},\"properties\":{\"%s\":%s}}",
            type, coordinates, this.key, id
        );
    }

    /**
     * Odczyt obiektów z wymyślonej usługi, która podaje je w tej warstwie.
     *
     * @param source Czytnik warstwy: adres usługi i numer warstwy na wynik
     * @param features Obiekty warstwy jako JSON
     * @param <T> Wynik czytnika
     * @return Wynik czytnika dla tej warstwy
     * @throws IOException Gdy usługa nie wstanie
     */
    public <T> T read(final BiFunction<String, Integer, T> source, final String... features)
        throws IOException {
        try (
            RunningFeatureServer server = new FakeFeatureServer(
                this.number,
                new JsonReply(String.format("{\"features\":[%s]}", String.join(",", features)))
            ).start()
        ) {
            return source.apply(server.service(), this.number);
        }
    }
}
