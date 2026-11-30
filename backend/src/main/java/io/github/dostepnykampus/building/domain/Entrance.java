/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.domain;

import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * Wejście budynku z karty budynku.
 *
 * <p>Wymagania: US2, US17, BR-24, US18.2, BR-27, BR-25, US3.3, BR-G6</p>
 *
 * @param id Identyfikator wejścia, np. node/1167953448
 * @param name Nazwa wejścia i to, czy nadał ją import
 * @param type Rodzaj wejścia z OpenStreetMap albo null
 * @param main Czy to wejście główne
 * @param place Miejsce wejścia: punkt, piętro i dostosowana ścieżka do niego
 * @param marking Oznaczenie wejścia
 * @param layer Obecność wejścia w warstwie wejść planów PWr z jej danymi
 * @since 0.1.0
 */
public record Entrance(
    String id,
    Name name,
    @Nullable String type,
    boolean main,
    Place place,
    Marking marking,
    Layer layer
) {

    /**
     * Miejsce wejścia i dostosowana ścieżka do niego.
     *
     * <p>Wymagania: US18.2, US3.3, BR-G6</p>
     *
     * @param location Położenie wejścia jako tekst punktu GeoJSON
     * @param floorId Piętro wejścia z listy pięter budynku albo null, gdy dane go nie podają
     * @param reach Dostosowana ścieżka, która prowadzi do wejścia, albo jej brak
     * @since 0.1.0
     */
    public record Place(String location, @Nullable String floorId, Reach reach) {
    }

    /**
     * Nazwa wejścia.
     *
     * <p>Wymagania: BR-25, BR-27</p>
     *
     * @param text Opis wejścia albo null, gdy ani dane, ani import go nie podają
     * @param generated Czy nazwę nadał import, a nie dane
     * @param place Opis położenia wejścia bez nazwy w danych
     * @since 0.1.0
     */
    public record Name(@Nullable String text, boolean generated, Approach place) {
    }

    /**
     * Oznaczenie wejścia z datą i źródłem.
     *
     * <p>Wymagania: BR-24, US17.3</p>
     *
     * @param marking Oznaczenie: ACCESSIBLE, INACCESSIBLE albo NO_DATA
     * @param markingDate Dzień oznaczenia w zapisie RRRR-MM-DD
     * @param markingSource Pochodzenie oznaczenia: IMPORT albo WALKTHROUGH
     * @since 0.1.0
     */
    public record Marking(String marking, String markingDate, String markingSource) {
    }

    /**
     * Wejście w warstwie wejść planów PWr albo poza nią.
     *
     * <p>Wymagania: BR-27, US17.3</p>
     *
     * @since 0.1.0
     */
    public sealed interface Layer permits Layer.Listed, Layer.Unlisted {

        /**
         * Wejście jest w warstwie wejść planów PWr.
         *
         * @param approach Opis dojścia z warstwy
         * @param door Drzwi wejścia z warstwy
         * @since 0.1.0
         */
        record Listed(Approach approach, Door door) implements Layer {
        }

        /**
         * Wejścia nie ma w warstwie wejść planów PWr.
         *
         * @since 0.1.0
         */
        record Unlisted() implements Layer {
        }
    }

    /**
     * Dostosowana ścieżka, na której leży wejście albo do której wejście ma dojście,
     * albo jej brak.
     *
     * <p>Wymagania: US3.3, NFR-19, BR-G6</p>
     *
     * @since 0.1.0
     */
    public sealed interface Reach permits Reach.OnPath, Reach.OffPath {

        /**
         * Do wejścia prowadzi ścieżka dostosowana.
         *
         * @param remarks Uwaga odcinka z danych PWr jako opis albo jego brak
         * @since 0.1.0
         */
        record OnPath(Approach remarks) implements Reach {
        }

        /**
         * Do wejścia nie prowadzi ścieżka dostosowana.
         *
         * @since 0.1.0
         */
        record OffPath() implements Reach {
        }
    }

    /**
     * Opis dojścia do wejścia albo jego położenia, gdy jest, albo jego brak.
     *
     * <p>Wymagania: BR-27, US3.3</p>
     *
     * @since 0.1.0
     */
    public sealed interface Approach permits Approach.Described, Approach.Undescribed {

        /**
         * Opis, jeśli jest.
         *
         * @return Opis albo pusty wynik
         */
        Optional<String> text();

        /**
         * Opis jest.
         *
         * @param description Opis, np. „Do wejścia prowadzą schody.” albo „Od wschodu.”
         * @since 0.1.0
         */
        record Described(String description) implements Approach {

            @Override
            public Optional<String> text() {
                return Optional.of(this.description);
            }
        }

        /**
         * Opisu nie ma.
         *
         * @since 0.1.0
         */
        record Undescribed() implements Approach {

            @Override
            public Optional<String> text() {
                return Optional.empty();
            }
        }
    }
}
