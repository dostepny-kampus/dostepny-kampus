/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path;

import java.util.List;

/**
 * Zapisane pochylnie z tego samego importu co odcinki ścieżek dostosowanych.
 *
 * <p>Wymagania: US1.4, NFR-40</p>
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface AccessibleRamps {

    /**
     * Wszystkie pochylnie.
     *
     * @return Pochylnie według identyfikatora; pusta lista przed pierwszym importem
     */
    List<Ramp> ramps();
}
