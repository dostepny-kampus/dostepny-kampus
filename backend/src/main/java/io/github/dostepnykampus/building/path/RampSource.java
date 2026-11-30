/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path;

import java.util.List;

/**
 * Pochylnie z warstwy usługi mapy kampusu PWr.
 *
 * <p>Wymagania: US1.4, NFR-40</p>
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface RampSource {

    /**
     * Pochylnie warstwy jako punkty GeoJSON w WGS 84. Obiekt bez identyfikatora albo bez punktu
     * z dwiema współrzędnymi jest pomijany.
     *
     * @param service Adres usługi FeatureServer
     * @param layer Numer warstwy
     * @return Pochylnie w kolejności usługi
     */
    List<Ramp> ramps(String service, int layer);
}
