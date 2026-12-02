/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.storage;

import io.github.dostepnykampus.dialogue.domain.DialogSession;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy cyklu życia, wygasania, historii konta i izolacji w {@link CaffeineSessionStore}.
 *
 * @since 0.1.0
 */
final class CaffeineSessionStoreTest {

    @Test
    void persistsUpdatesAndRecoversFreshSessionAfterIdleExpiration() {
        final AtomicLong clock = new AtomicLong(0L);
        final CaffeineSessionStore store = new CaffeineSessionStore(clock::get);
        final UUID id = UUID.fromString("33333333-3333-3333-3333-333333333333");
        final DialogSession first = store.update(id, "", session -> session.withBuilding("C-13"));
        final DialogSession second = store.update(id, "", DialogSession::withMiss);
        clock.addAndGet(Duration.ofMinutes(31L).toNanos());
        final DialogSession renewed = store.update(id, "", DialogSession::withMiss);
        Assertions.assertEquals(
            List.of("C-13", "C-13", 1, "", 1),
            List.of(
                first.building(),
                second.building(),
                second.misses(),
                renewed.building(),
                renewed.misses()
            ),
            "Magazyn powinien utrwalić stan między turami i otworzyć nową sesję po wygaśnięciu"
        );
    }

    @Test
    void isolatesSignedInSessionFromDifferentAccountOwner() {
        final CaffeineSessionStore store = new CaffeineSessionStore();
        final UUID id = UUID.fromString("44444444-4444-4444-4444-444444444444");
        store.update(id, "user-1", session -> session.withBuilding("D-21"));
        Assertions.assertEquals(
            List.of(false, "D-21", true),
            List.of(
                store.find(id, "user-2").isPresent(),
                store.find(id, "user-1").orElseThrow().building(),
                !store.update(id, "user-2", session -> session.withBuilding("A-1")).id().equals(id)
            ),
            "Inne konto nie powinno odczytać ani nadpisać cudzej sesji dialogu"
        );
    }

    @Test
    void tracksCurrentSessionPerSignedInOwnerAndResetsWithoutAffectingOthers() {
        final CaffeineSessionStore store = new CaffeineSessionStore();
        final UUID first = UUID.fromString("55555555-5555-5555-5555-555555555555");
        final UUID second = UUID.fromString("66666666-6666-6666-6666-666666666666");
        store.update(first, "user-1", session -> session.withExchange("Wejście C-13", "Gotowe."));
        store.update(second, "user-2", session -> session.withExchange("Winda A-1", "Działa."));
        final int before = store.current("user-1").orElseThrow().history().size();
        store.reset("user-1");
        store.reset("");
        Assertions.assertEquals(
            List.of(1, false, true, false),
            List.of(
                before,
                store.current("user-1").isPresent(),
                store.current("user-2").isPresent(),
                store.current("").isPresent()
            ),
            "Reset powinien wyczyścić tylko bieżącą rozmowę właściciela i ignorować gościa"
        );
    }
}
