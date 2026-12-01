/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.application;

import io.github.dostepnykampus.shared.error.InvalidInput;
import io.github.dostepnykampus.shared.error.TooLargeBody;
import io.github.dostepnykampus.speech.domain.SpeechEngine;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Waliduje nagranie WAV w pamięci i przekazuje je do usługi mowy. @since 0.1.0 */
@Service
public final class SpeechService {

    /** Maksymalny rozmiar nagrania w bajtach. */
    public static final int MAX_BYTES = 1_000_000;
    /** Minimalna długość nagłówka WAV. */
    private static final int HEADER_BYTES = 44;
    /** Port usługi rozpoznawania mowy. */
    private final SpeechEngine engine;
    /**
     * Tworzy serwis rozpoznawania mowy.
     * @param engine Port usługi mowy
     */
    public SpeechService(final SpeechEngine engine) {
        this.engine = engine;
    }
    /**
     * Sprawdza rozmiar i nagłówek WAV, po czym rozpoznaje mowę w pamięci.
     * @param raw Bajty nagrania WAV
     * @return Rozpoznany tekst albo pusty wynik przy braku mowy
     */
    public Optional<String> transcribe(final byte[] raw) {
        if (raw.length > SpeechService.MAX_BYTES) {
            throw new TooLargeBody("Nagranie przekracza limit 1 000 000 bajtów");
        }
        if (raw.length <= SpeechService.HEADER_BYTES
            || raw[0] != 'R' || raw[1] != 'I' || raw[2] != 'F' || raw[3] != 'F'
            || raw[8] != 'W' || raw[9] != 'A' || raw[10] != 'V' || raw[11] != 'E') {
            throw new InvalidInput("Wymagane niepuste nagranie w formacie WAV");
        }
        return this.engine.transcribe(raw);
    }
}
