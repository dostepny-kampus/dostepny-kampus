/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.application;

import java.util.concurrent.atomic.AtomicInteger;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

/**
 * Krok importu konturów dzieli kontury raz na uruchomienie.
 *
 * <p>Wymagania: US16.1, NFR-40</p>
 *
 * @since 0.1.0
 */
final class OutlineImportTest {

    @Test
    void splitsOutlinesOncePerRun() {
        final AtomicInteger calls = new AtomicInteger();
        new OutlineImport(calls::incrementAndGet).run(new DefaultApplicationArguments());
        MatcherAssert.assertThat(
            "Krok nie wywołał podziału konturów dokładnie raz", calls.get(), Matchers.is(1)
        );
    }
}
