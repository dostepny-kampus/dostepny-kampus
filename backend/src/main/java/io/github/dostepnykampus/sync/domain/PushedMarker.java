/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.sync.domain;

import java.util.UUID;

/**
 * Znacznik piętra obejrzanego z paczki telefonu po sprawdzeniu wymaganych pól.
 *
 * <p>Wymagania: US15.1, BR-20</p>
 *
 * @since 0.1.0
 */
public sealed interface PushedMarker permits PushedMarker.Building, PushedMarker.Floor {

    /**
     * Identyfikator znacznika nadany w telefonie.
     *
     * @return Identyfikator znacznika
     */
    UUID id();

    /**
     * Symbol budynku znacznika.
     *
     * @return Symbol budynku
     */
    String building();

    /**
     * Identyfikator konta z tokenu.
     *
     * @return Autor znacznika
     */
    String author();

    /**
     * Znacznik całego budynku podstawowego.
     *
     * @param id Identyfikator znacznika nadany w telefonie
     * @param building Symbol budynku
     * @param author Identyfikator konta z tokenu
     * @since 0.1.0
     */
    record Building(UUID id, String building, String author) implements PushedMarker {
    }

    /**
     * Znacznik piętra budynku szczegółowego.
     *
     * @param id Identyfikator znacznika nadany w telefonie
     * @param building Symbol budynku
     * @param floor Identyfikator piętra w budynku
     * @param author Identyfikator konta z tokenu
     * @since 0.1.0
     */
    record Floor(UUID id, String building, String floor, String author) implements PushedMarker {
    }
}
