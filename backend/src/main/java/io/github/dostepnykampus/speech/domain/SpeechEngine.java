/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.domain;

import java.util.Optional;

/**
 * Port usługi rozpoznawania mowy z nagrania WAV w pamięci.
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface SpeechEngine {

    /**
     * Rozpoznaje mowę w języku polskim z nagrania WAV.
     *
     * @param wav Nagranie WAV w pamięci
     * @return Rozpoznany tekst albo pusty wynik przy braku mowy
     */
    Optional<String> transcribe(byte[] wav);
}
