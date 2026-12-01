/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */

/**
 * Zadanie: przekazanie nagrania głosu w pamięci do usługi rozpoznawania mowy.
 *
 * <p>API: {@link io.github.dostepnykampus.speech.api.SpeechRecognition};
 * HTTP POST /speech/transcriptions.</p>
 *
 * <p>Zależności: {@code shared}.</p>
 *
 * <p>Nie robi: nie zapisuje nagrań na dysk i nie loguje treści nagrania ani transkrypcji.</p>
 *
 * <p>Kiedy dodawać tutaj: obsługa rozpoznawania mowy i komunikacja z usługą {@code mowa}.</p>
 *
 * @since 0.1.0
 */
@ApplicationModule(allowedDependencies = "shared")
@NullMarked
package io.github.dostepnykampus.speech;

import org.jspecify.annotations.NullMarked;
import org.springframework.modulith.ApplicationModule;
