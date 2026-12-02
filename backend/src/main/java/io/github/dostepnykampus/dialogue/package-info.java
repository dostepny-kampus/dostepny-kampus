/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

/**
 * Zadanie: deterministyczny silnik dialogu głosowego i tekstowego.
 *
 * <p>API: HTTP POST /voice/turns oraz GET i DELETE /voice/turns/current.</p>
 *
 * <p>Zależności: {@code speech :: api}, {@code building :: api}, {@code barrier :: api},
 * {@code shared}.</p>
 *
 * <p>Nie robi: nie zapisuje wypowiedzi ani nagrań i nie zmienia danych barier.</p>
 *
 * <p>Kiedy dodawać tutaj: NLU, emocje, polityka, NLG i obsługa tur rozmowy.</p>
 *
 * @since 0.1.0
 */
@ApplicationModule(
    allowedDependencies = {"speech :: api", "building :: api", "barrier :: api", "shared"}
)
@NullMarked
package io.github.dostepnykampus.dialogue;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
