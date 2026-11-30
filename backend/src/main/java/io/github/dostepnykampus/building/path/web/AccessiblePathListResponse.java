/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRawValue;
import io.github.dostepnykampus.building.domain.FloorList;
import io.github.dostepnykampus.building.path.AccessiblePath;
import io.github.dostepnykampus.building.path.Ramp;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Odcinki ścieżek dostosowanych i pochylnie w odpowiedzi HTTP, zgodne ze schematem
 * AccessiblePathList.
 *
 * <p>Wymagania: US1.4, NFR-40</p>
 *
 * @param source Nazwa źródła danych PWr
 * @param paths Odcinki według identyfikatora
 * @param ramps Pochylnie według identyfikatora
 * @since 0.1.0
 */
public record AccessiblePathListResponse(String source, List<Path> paths, List<Point> ramps) {

    /**
     * Odpowiedź z odcinków i pochylni.
     *
     * @param paths Odcinki według identyfikatora
     * @param ramps Pochylnie według identyfikatora
     */
    public AccessiblePathListResponse(final List<AccessiblePath> paths, final List<Ramp> ramps) {
        this(
            FloorList.PWR_SOURCE, paths.stream().map(Path::new).toList(),
            ramps.stream().map(Point::new).toList()
        );
    }

    /**
     * Odcinek w odpowiedzi HTTP, zgodny ze schematem AccessiblePath; bez uwagi pola remarks nie ma.
     *
     * @param id Identyfikator odcinka
     * @param line Przebieg odcinka jako GeoJSON
     * @param remarks Uwaga odcinka z danych PWr; null bez uwagi
     * @since 0.1.0
     */
    public record Path(
        String id, @JsonRawValue String line,
        @JsonInclude(JsonInclude.Include.NON_NULL) @Nullable String remarks
    ) {

        /**
         * Odpowiedź z odcinka.
         *
         * @param path Odcinek ścieżki dostosowanej
         */
        public Path(final AccessiblePath path) {
            this(path.id(), path.line(), path.remarks());
        }
    }

    /**
     * Pochylnia w odpowiedzi HTTP, zgodna ze schematem Ramp.
     *
     * @param id Identyfikator pochylni
     * @param point Położenie pochylni jako GeoJSON
     * @since 0.1.0
     */
    public record Point(String id, @JsonRawValue String point) {

        /**
         * Odpowiedź z pochylni.
         *
         * @param ramp Pochylnia z mapy kampusu
         */
        public Point(final Ramp ramp) {
            this(ramp.id(), ramp.point());
        }
    }
}
