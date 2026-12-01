/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.application;

import io.github.dostepnykampus.speech.api.AsrOutcome;
import io.github.dostepnykampus.speech.api.SpeechRecognition;
import io.github.dostepnykampus.speech.domain.SpeechEngine;
import io.github.dostepnykampus.speech.domain.ValidatedWav;
import org.springframework.stereotype.Service;

/**
 * Przypadek użycia rozpoznawania mowy: sprawdza nagranie WAV w pamięci i przekazuje je do silnika.
 *
 * <p>Wymagania: US4, BR-8, NFR-34, NFR-57</p>
 *
 * @since 0.1.0
 */
@Service
public final class SpeechService implements SpeechRecognition {

    /** Port silnika rozpoznawania mowy. */
    private final SpeechEngine engine;

    /**
     * Tworzy usługę z portem silnika rozpoznawania mowy.
     *
     * @param engine Port silnika rozpoznawania mowy
     */
    public SpeechService(final SpeechEngine engine) {
        this.engine = engine;
    }

    @Override
    public AsrOutcome recognize(final byte[] wav) {
        return this.engine.transcribe(new ValidatedWav(wav).bytes());
    }
}
