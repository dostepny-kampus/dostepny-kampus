/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

/**
 * Zadanie: przekazanie nagrania głosu w pamięci do usługi rozpoznawania mowy.
 * API: brak; HTTP POST /speech/transcriptions. Zależności: {@code shared}.
 * Nie zapisuje nagrań na dysk i nie loguje treści nagrania ani transkrypcji.
 *
 * @since 0.1.0
 */
@ApplicationModule(allowedDependencies = "shared")
@NullMarked
package io.github.dostepnykampus.speech;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
