/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path.json;

import io.github.dostepnykampus.building.json.FakeFeatureServer;
import io.github.dostepnykampus.building.json.JsonReply;
import io.github.dostepnykampus.building.json.RunningFeatureServer;
import io.github.dostepnykampus.building.path.AccessiblePath;
import java.io.IOException;
import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Klient usługi ArcGIS zamienia wymyśloną odpowiedź warstwy ścieżek dostosowanych na odcinki
 * z identyfikatorem GlobalID i linią GeoJSON.
 *
 * <p>Wymagania: US1.4, NFR-40</p>
 *
 * @since 0.1.0
 */
final class ArcgisPathsTest {

    /**
     * Linia z dwoma punktami.
     */
    private static final String LINE = "[[17.1,51.1],[17.2,51.2]]";

    @Test
    void readsGlobalIdAndLine() throws IOException {
        MatcherAssert.assertThat(
            "Odcinek nie ma identyfikatora GlobalID albo linii z odpowiedzi usługi",
            ArcgisPathsTest.read(
                ArcgisPathsTest.feature("\"{AB-1}\"", "LineString", ArcgisPathsTest.LINE)
            ),
            Matchers.contains(
                new AccessiblePath(
                    "{AB-1}",
                    String.format(
                        "{\"type\":\"LineString\",\"coordinates\":%s}", ArcgisPathsTest.LINE
                    )
                )
            )
        );
    }

    @Test
    void readsRemarksWithoutSpacesAndSkipsBlankOnes() throws IOException {
        MatcherAssert.assertThat(
            "Uwaga nie straciła odstępów na końcach albo uwaga ze spacji nie dała braku",
            ArcgisPathsTest.read(
                ArcgisPathsTest.remarked("A", "\" Na ścieżkę wystaje krzak \""),
                ArcgisPathsTest.remarked("B", "\" \"")
            ).stream().map(AccessiblePath::remarks).toList(),
            Matchers.contains("Na ścieżkę wystaje krzak", null)
        );
    }

    @Test
    void skipsFeatureWithoutIdOrTwoPoints() throws IOException {
        MatcherAssert.assertThat(
            "Obiekt bez GlobalID, bez linii albo z linią krótszą niż dwa punkty dał odcinek",
            ArcgisPathsTest.read(
                ArcgisPathsTest.feature("null", "LineString", ArcgisPathsTest.LINE),
                ArcgisPathsTest.feature("\" \"", "LineString", ArcgisPathsTest.LINE),
                ArcgisPathsTest.feature("\"B\"", "LineString", "[[17.1,51.1]]"),
                "{\"geometry\":null,\"properties\":{\"GlobalID\":\"C\"}}"
            ),
            Matchers.<AccessiblePath>empty()
        );
    }

    @Test
    void splitsMultiLineIntoNumberedPaths() throws IOException {
        MatcherAssert.assertThat(
            "Części MultiLineString nie dały osobnych odcinków z numerem części",
            ArcgisPathsTest.read(
                ArcgisPathsTest.feature(
                    "\"M\"", "MultiLineString",
                    String.format(
                        "[%s,[[17.3,51.3]],%s]", ArcgisPathsTest.LINE, ArcgisPathsTest.LINE
                    )
                )
            ).stream().map(AccessiblePath::id).toList(),
            Matchers.contains("M/1", "M/3")
        );
    }

    private static String remarked(final String id, final String remarks) {
        return String.format(
            "{\"geometry\":{\"type\":\"LineString\",\"coordinates\":%s},%s}",
            ArcgisPathsTest.LINE,
            String.format("\"properties\":{\"GlobalID\":\"%s\",\"Uwagi\":%s}", id, remarks)
        );
    }

    private static String feature(final String id, final String type, final String coordinates) {
        return String.format(
            "{\"geometry\":{\"type\":\"%s\",\"coordinates\":%s},\"properties\":{\"GlobalID\":%s}}",
            type, coordinates, id
        );
    }

    private static List<AccessiblePath> read(final String... features) throws IOException {
        try (
            RunningFeatureServer server = new FakeFeatureServer(
                2,
                new JsonReply(
                    String.format("{\"features\":[%s]}", String.join(",", features))
                )
            ).start()
        ) {
            return new ArcgisPaths(JsonMapper.builder().build()).paths(server.service(), 2);
        }
    }
}
