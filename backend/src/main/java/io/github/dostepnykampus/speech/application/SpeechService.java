/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.application;

import io.github.dostepnykampus.speech.domain.SpeechEngine;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Przekazuje nagranie WAV w pamięci do usługi rozpoznawania mowy.
 *
 * @since 0.1.0
 */
@Service
public final class SpeechService {

    /** Port usługi rozpoznawania mowy. */
    private final SpeechEngine engine;

    /**
     * Tworzy serwis rozpoznawania mowy.
     *
     * @param engine Port usługi mowy
     */
    public SpeechService(final SpeechEngine engine) {
        this.engine = engine;
    }

    /**
     * Rozpoznaje mowę z nagrania WAV w pamięci.
     *
     * @param raw Bajty nagrania WAV
     * @return Rozpoznany tekst albo pusty wynik przy braku mowy
     */
    public Optional<String> transcribe(final byte[] raw) {
        return this.engine.transcribe(raw);
    }
}
