/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.domain;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy niezmienników i przejść sesji dialogu ({@link DialogSession}).
 *
 * @since 0.1.0
 */
final class DialogSessionTest {

    @Test
    void enforcesOwnershipWindowOfThreeTonesAndMissResetOnBuilding() {
        final UUID id = UUID.fromString("11111111-1111-1111-1111-111111111111");
        final DialogSession guest = new DialogSession(id, "");
        final DialogSession signed = new DialogSession(id, "user-1")
            .withMiss()
            .withDraft(new DialogSession.Draft("C-13", "VERTICAL"))
            .withTone("NEUTRAL")
            .withTone("CALM")
            .withTone("REASSURING")
            .withTone("CALM");
        final DialogSession focused = signed.withBuilding("D-21");
        Assertions.assertEquals(
            List.of(
                true, true, false,
                1, 0,
                "D-21",
                new DialogSession.Draft("C-13", "VERTICAL"),
                List.of("CALM", "REASSURING", "CALM")
            ),
            List.of(
                guest.ownedBy("other"),
                signed.ownedBy("user-1"),
                signed.ownedBy("user-2"),
                signed.misses(),
                focused.misses(),
                focused.building(),
                focused.draft(),
                focused.tones()
            ),
            "Sesja powinna pilnować właściciela, zerować próby dla budynku i trzymać 3 tony"
        );
    }

    @Test
    void rejectsNegativeMissCounter() {
        final UUID id = UUID.fromString("22222222-2222-2222-2222-222222222222");
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new DialogSession(id, "", "", new DialogSession.Draft("", ""), -1, List.of()),
            "Ujemna liczba nieudanych prób powinna zostać odrzucona"
        );
    }
}
