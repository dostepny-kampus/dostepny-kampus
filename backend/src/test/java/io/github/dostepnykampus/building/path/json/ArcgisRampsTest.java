/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path.json;

import io.github.dostepnykampus.building.json.FeatureLayer;
import io.github.dostepnykampus.building.path.Ramp;
import java.io.IOException;
import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Klient usługi ArcGIS zamienia wymyśloną odpowiedź warstwy pochylni na pochylnie
 * z identyfikatorem FID i punktem GeoJSON.
 *
 * <p>Wymagania: US1.4, NFR-40</p>
 *
 * @since 0.1.0
 */
final class ArcgisRampsTest {

    /**
     * Warstwa pochylni z identyfikatorem w polu FID.
     */
    private static final FeatureLayer LAYER = new FeatureLayer(4, "FID");

    /**
     * Punkt z dwiema współrzędnymi.
     */
    private static final String POINT = "[17.1,51.1]";

    @Test
    void readsObjectNumberAndPoint() throws IOException {
        MatcherAssert.assertThat(
            "Pochylnia nie ma numeru obiektu FID albo punktu z odpowiedzi usługi",
            ArcgisRampsTest.read(ArcgisRampsTest.point("7", ArcgisRampsTest.POINT)),
            Matchers.contains(
                new Ramp("7", "{\"type\":\"Point\",\"coordinates\":[17.1,51.1]}")
            )
        );
    }

    @Test
    void skipsFeatureWithoutNumberOrPoint() throws IOException {
        MatcherAssert.assertThat(
            "Obiekt bez FID, bez punktu albo z punktem bez dwóch współrzędnych dał pochylnię",
            ArcgisRampsTest.read(
                ArcgisRampsTest.point("null", ArcgisRampsTest.POINT),
                ArcgisRampsTest.point("\"8\"", ArcgisRampsTest.POINT),
                ArcgisRampsTest.point("9", "[17.1]"),
                ArcgisRampsTest.LAYER.feature("10", "LineString", "[[17.1,51.1],[17.2,51.2]]"),
                "{\"geometry\":null,\"properties\":{\"FID\":11}}"
            ),
            Matchers.<Ramp>empty()
        );
    }

    private static String point(final String id, final String coordinates) {
        return ArcgisRampsTest.LAYER.feature(id, "Point", coordinates);
    }

    private static List<Ramp> read(final String... features) throws IOException {
        return ArcgisRampsTest.LAYER.read(
            new ArcgisRamps(JsonMapper.builder().build())::ramps, features
        );
    }
}
