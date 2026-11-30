/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.sync.domain;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Znacznik piętra obejrzanego z paczki telefonu po sprawdzeniu wymaganych pól.
 *
 * <p>Wymagania: US15.1, BR-20</p>
 *
 * @param id Identyfikator znacznika nadany w telefonie
 * @param building Symbol budynku
 * @param floor Piętro obejrzane albo null w budynku podstawowym
 * @param author Identyfikator konta z tokenu
 * @since 0.1.0
 */
public record PushedMarker(UUID id, String building, @Nullable String floor, String author) {
}
