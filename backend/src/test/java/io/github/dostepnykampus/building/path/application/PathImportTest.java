/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path.application;

import io.github.dostepnykampus.building.application.CampusMapSettings;
import io.github.dostepnykampus.building.path.AccessiblePath;
import io.github.dostepnykampus.building.path.Ramp;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

/**
 * Krok importu ścieżek czyta warstwy ścieżek i pochylni z usługi mapy kampusu z ustawień
 * i zastępuje nimi zapisane odcinki i pochylnie.
 *
 * <p>Wymagania: US1.4, NFR-40, NFR-47</p>
 *
 * @since 0.1.0
 */
final class PathImportTest {

    /**
     * Usługa mapy kampusu z warstwą ścieżek 2 i pochylni 4.
     */
    private static final CampusMapSettings CAMPUS = new CampusMapSettings(
        URI.create("https://kampus.test/Kampus/FeatureServer"),
        new CampusMapSettings.Layers(29, 2, 4)
    );

    @Test
    void replacesPathsAndRampsWithLayersFromCampusMapSettings() {
        final List<String> asked = new ArrayList<>(2);
        final List<List<?>> saved = new ArrayList<>(1);
        final List<AccessiblePath> paths = List.of(new AccessiblePath("a", "{}"));
        final List<Ramp> ramps = List.of(new Ramp("7", "{}"));
        new PathImport(
            PathImportTest.CAMPUS,
            (service, layer) -> {
                asked.add(String.format("%s/%d", service, layer));
                return paths;
            },
            (service, layer) -> {
                asked.add(String.format("%s/%d", service, layer));
                return ramps;
            },
            (stored, found) -> saved.add(List.of(stored, found))
        ).run(new DefaultApplicationArguments());
        MatcherAssert.assertThat(
            "Import nie przeczytał obu warstw z ustawień albo nie zastąpił nimi danych",
            List.of(asked, saved),
            Matchers.contains(
                List.of(
                    "https://kampus.test/Kampus/FeatureServer/2",
                    "https://kampus.test/Kampus/FeatureServer/4"
                ),
                List.of(List.of(paths, ramps))
            )
        );
    }

    @Test
    void keepsStoredDataWhenRampLayerFails() {
        final List<List<?>> saved = new ArrayList<>(0);
        final PathImport step = new PathImport(
            PathImportTest.CAMPUS,
            (service, layer) -> List.of(new AccessiblePath("a", "{}")),
            (service, layer) -> {
                throw new IllegalStateException("/Kampus/FeatureServer/4/query");
            },
            (stored, found) -> saved.add(List.of(stored, found))
        );
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> step.run(new DefaultApplicationArguments()),
            "Błąd warstwy pochylni nie przerwał importu"
        );
        MatcherAssert.assertThat(
            "Import zapisał odcinki mimo błędu warstwy pochylni",
            saved,
            Matchers.empty()
        );
    }
}
