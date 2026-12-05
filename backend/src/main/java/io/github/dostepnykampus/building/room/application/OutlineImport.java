/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.application;

import io.github.dostepnykampus.building.application.PwrImportStep;
import io.github.dostepnykampus.building.room.SharedOutlines;
import org.springframework.boot.ApplicationArguments;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Trzeci krok importu PWr (ADR-0012): po zapisie planów dzieli kontur wspólny dla budynków
 * szczegółowych z pomieszczeniami na części budynków. Krok nie pobiera danych z usług, więc
 * opcja --budynek go nie ogranicza.
 *
 * <p>Wymagania: US16.1, NFR-40</p>
 *
 * @since 0.1.0
 */
@Component
@Profile("import-pwr")
@Order(3)
final class OutlineImport implements PwrImportStep {

    /**
     * Podział konturów.
     */
    private final SharedOutlines outlines;

    OutlineImport(final SharedOutlines outlines) {
        this.outlines = outlines;
    }

    @Override
    public void run(final ApplicationArguments args) {
        this.outlines.split();
    }
}
