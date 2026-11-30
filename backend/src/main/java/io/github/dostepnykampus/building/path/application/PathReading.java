/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path.application;

import io.github.dostepnykampus.building.path.AccessiblePath;
import io.github.dostepnykampus.building.path.AccessiblePaths;
import io.github.dostepnykampus.building.path.AccessibleRamps;
import io.github.dostepnykampus.building.path.Ramp;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Odczyt ścieżek dostosowanych i pochylni dla warstwy web: kontroler nie sięga do portów
 * {@link AccessiblePaths} i {@link AccessibleRamps}, tylko do tej usługi.
 *
 * <p>Wymagania: US1.4</p>
 *
 * @since 0.1.0
 */
@Service
public final class PathReading {

    /**
     * Port odczytu odcinków.
     */
    private final AccessiblePaths paths;

    /**
     * Port odczytu pochylni.
     */
    private final AccessibleRamps ramps;

    PathReading(final AccessiblePaths paths, final AccessibleRamps ramps) {
        this.paths = paths;
        this.ramps = ramps;
    }

    /**
     * Wszystkie odcinki ścieżek dostosowanych.
     *
     * @return Odcinki według identyfikatora; pusta lista przed pierwszym importem
     */
    public List<AccessiblePath> paths() {
        return this.paths.all();
    }

    /**
     * Wszystkie pochylnie.
     *
     * @return Pochylnie według identyfikatora; pusta lista przed pierwszym importem
     */
    public List<Ramp> ramps() {
        return this.ramps.ramps();
    }
}
