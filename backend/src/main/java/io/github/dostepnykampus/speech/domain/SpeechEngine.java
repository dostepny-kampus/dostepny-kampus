/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.domain;

import io.github.dostepnykampus.speech.api.AsrOutcome;

/**
 * Port usługi rozpoznawania mowy ze sprawdzonego nagrania WAV w pamięci.
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface SpeechEngine {

    /**
     * Rozpoznaje mowę w języku polskim ze sprawdzonego nagrania WAV.
     *
     * @param wav Sprawdzone bajty nagrania WAV w pamięci
     * @return Zamknięty wynik rozpoznania bez wartości pustych
     */
    AsrOutcome transcribe(byte[] wav);
}
