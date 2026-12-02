/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.api;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Odczyt danych dostępności potrzebnych do wskazania miejsca na kampusie.
 *
 * <p>Wymagania: BR-25, US18.1</p>
 *
 * @since 0.1.0
 */
public interface CampusGuidance {

    /**
     * Zwraca zbiór wszystkich znanych symboli budynków kampusu.
     *
     * @return Niemutowalny zbiór symboli, np. {@code C-13}, {@code A-1}
     */
    Set<String> symbols();

    /**
     * Odczytuje symbol i nazwę budynku.
     *
     * @param symbol Symbol budynku
     * @return Budynek albo pusty wynik dla nieznanego symbolu
     */
    Optional<BuildingSummary> building(String symbol);

    /**
     * Odczytuje zalecane wejście do budynku.
     *
     * @param symbol Symbol budynku
     * @param severities Najwyższa uciążliwość przyjętych barier według identyfikatora wejścia
     * @return Zalecane wejście albo pusty wynik, gdy brak budynku lub odpowiedniego wejścia
     */
    Optional<EntranceView> entrance(String symbol, Map<String, Integer> severities);

    /**
     * Wyszukuje sale w budynku po początku numeru.
     *
     * @param symbol Symbol budynku
     * @param number Numer sali albo jego początek
     * @return Najwyżej 50 dopasowań, dokładne przed dopasowaniami po początku
     */
    List<RoomMatch> rooms(String symbol, String number);

    /**
     * Odczytuje przystanki wind i piętra toalet z planów budynku.
     *
     * @param symbol Symbol budynku
     * @return Wpisy od najniższego piętra, puste przy braku danych
     */
    List<Facility> facilities(String symbol);

    /**
     * Identyfikacja budynku.
     *
     * @param symbol Symbol budynku
     * @param label Nazwa z danych albo symbol, gdy dane nie podają nazwy
     * @since 0.1.0
     */
    record BuildingSummary(String symbol, String label) {
    }

    /**
     * Zalecane wejście do pokazania na mapie.
     *
     * @param id Identyfikator wejścia
     * @param label Nazwa do wyświetlenia
     * @since 0.1.0
     */
    record EntranceView(String id, String label) {
    }

    /**
     * Znaleziona sala do pokazania na planie.
     *
     * @param id Identyfikator sali na piętrze
     * @param number Numer sali
     * @param floorId Identyfikator piętra
     * @param floorLabel Etykieta piętra
     * @since 0.1.0
     */
    record RoomMatch(String id, String number, String floorId, String floorLabel) {
    }

    /**
     * Wyposażenie zaznaczone na piętrze.
     *
     * @since 0.1.0
     */
    sealed interface Facility permits LiftStop, ToiletFloor {
    }

    /**
     * Piętro obsługiwane przez szyb windy.
     *
     * @param shaft Identyfikator szybu
     * @param floorId Identyfikator piętra
     * @param floorLabel Etykieta piętra
     * @since 0.1.0
     */
    record LiftStop(String shaft, String floorId, String floorLabel) implements Facility {
    }

    /**
     * Piętro z toaletą danego rodzaju.
     *
     * @param floorId Identyfikator piętra
     * @param floorLabel Etykieta piętra
     * @param accessible Czy plan oznacza toaletę jako dostępną
     * @since 0.1.0
     */
    record ToiletFloor(String floorId, String floorLabel, boolean accessible) implements Facility {
    }
}
