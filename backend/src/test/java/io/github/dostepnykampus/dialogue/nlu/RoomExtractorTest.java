/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.nlu;

import io.github.dostepnykampus.dialogue.domain.SlotResolution;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy rozpoznawania numeru sali ({@link RoomExtractor}).
 *
 * @since 0.1.0
 */
final class RoomExtractorTest {

    @Test
    void extractsExplicitAndStandaloneRoomsWithoutBuildingCollision() {
        final RoomExtractor extractor = new RoomExtractor();
        Assertions.assertEquals(
            List.of("329", "1.14", "329A"),
            List.of(
                extractor.extract("sala 329 w c 13"),
                extractor.extract("do pokoju 1.14 w c 13"),
                extractor.extract("329a w c 13 na 2 pietrze")
            ).stream()
                .map(SlotResolution.Confident.class::cast)
                .map(found -> found.candidate().value())
                .toList(),
            "Ekstraktor powinien zwrócić dokładny numer sali bez kolizji z budynkiem i piętrem"
        );
    }

    @Test
    void reportsAmbiguousOrMissingRoomWhenMultipleOrNoneFound() {
        final RoomExtractor extractor = new RoomExtractor();
        Assertions.assertEquals(
            List.of(
                new SlotResolution.Ambiguous<>(
                    List.of(
                        new SlotResolution.Candidate<>("329", 1.0d),
                        new SlotResolution.Candidate<>("330", 1.0d)
                    )
                ),
                new SlotResolution.Missing<>()
            ),
            List.of(
                extractor.extract("sala 329 albo sala 330"),
                extractor.extract("wejscie do c 13 na 2 pietrze")
            ),
            "Ekstraktor powinien zgłosić niejednoznaczność albo brak numeru sali"
        );
    }
}
