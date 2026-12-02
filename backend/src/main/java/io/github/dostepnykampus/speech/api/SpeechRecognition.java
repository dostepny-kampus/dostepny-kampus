/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.api;

/**
 * Kontrakt modułu mowy: sprawdzenie nagrania WAV i rozpoznanie wypowiedzi w pamięci.
 *
 * <p>Wymagania: US4, BR-8, NFR-34, NFR-57</p>
 *
 * @since 0.1.0
 */
@FunctionalInterface
public interface SpeechRecognition {

    /** Maksymalny rozmiar nagrania WAV w bajtach (2 MB). */
    int MAX_BYTES = 2_000_000;

    /** Maksymalny czas trwania nagrania WAV w sekundach. */
    long MAX_SECONDS = 60L;

    /**
     * Rozpoznaje mowę w języku polskim z nagrania WAV przekazanego w pamięci.
     *
     * @param wav Nagranie WAV (PCM, do 2 000 000 bajtów i do 60 sekund)
     * @return Zamknięty wynik rozpoznania bez wartości pustych
     */
    AsrOutcome recognize(byte[] wav);
}
