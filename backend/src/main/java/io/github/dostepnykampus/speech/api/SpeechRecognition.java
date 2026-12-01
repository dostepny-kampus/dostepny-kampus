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

    /** Maksymalny rozmiar nagrania WAV w bajtach. */
    int MAX_BYTES = 1_000_000;

    /** Maksymalny czas trwania nagrania WAV w sekundach. */
    long MAX_SECONDS = 30L;

    /**
     * Rozpoznaje mowę w języku polskim z nagrania WAV przekazanego w pamięci.
     *
     * @param wav Nagranie WAV (PCM, do 1 000 000 bajtów i do 30 sekund)
     * @return Zamknięty wynik rozpoznania bez wartości pustych
     */
    AsrOutcome recognize(byte[] wav);
}
