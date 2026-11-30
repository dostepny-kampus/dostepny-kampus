/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path.json;

import io.github.dostepnykampus.building.json.ArcgisLayers;
import io.github.dostepnykampus.building.path.Ramp;
import io.github.dostepnykampus.building.path.RampSource;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Pochylnie z obiektów warstwy usługi ArcGIS PWr, które pobiera {@link ArcgisLayers}. Warstwa
 * nie ma pola GlobalID, więc identyfikatorem pochylni jest numer obiektu FID.
 *
 * <p>Wymagania: US1.4, NFR-40</p>
 *
 * @since 0.1.0
 */
@Component
final class ArcgisRamps implements RampSource {

    /**
     * Warstwy usługi ArcGIS.
     */
    private final ArcgisLayers layers;

    /**
     * Budowniczy punktu GeoJSON.
     */
    private final ObjectMapper mapper;

    @Autowired
    ArcgisRamps(final ObjectMapper mapper) {
        this(new ArcgisLayers(mapper), mapper);
    }

    ArcgisRamps(final ArcgisLayers layers, final ObjectMapper mapper) {
        this.layers = layers;
        this.mapper = mapper;
    }

    @Override
    public List<Ramp> ramps(final String service, final int layer) {
        return this.layers.shapes(service, layer).stream().flatMap(this::ramp).toList();
    }

    private Stream<Ramp> ramp(final JsonNode feature) {
        final JsonNode number = feature.path("properties").path("FID");
        final JsonNode geometry = feature.path("geometry");
        final JsonNode coordinates = geometry.path("coordinates");
        final Stream<Ramp> result;
        if (number.isIntegralNumber() && "Point".equals(geometry.path("type").asString(""))
            && ArcgisRamps.position(coordinates)) {
            result = Stream.of(
                new Ramp(
                    String.valueOf(number.asLong()),
                    this.mapper.createObjectNode().put("type", "Point")
                        .set("coordinates", coordinates).toString()
                )
            );
        } else {
            result = Stream.empty();
        }
        return result;
    }

    private static boolean position(final JsonNode coordinates) {
        return coordinates.isArray() && coordinates.size() == 2
            && coordinates.get(0).isNumber() && coordinates.get(1).isNumber();
    }
}
