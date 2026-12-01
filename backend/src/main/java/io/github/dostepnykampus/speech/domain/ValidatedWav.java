/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.domain;

import io.github.dostepnykampus.shared.error.InvalidInput;
import io.github.dostepnykampus.shared.error.TooLargeBody;
import io.github.dostepnykampus.speech.api.SpeechRecognition;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Walidacja nagrania WAV PCM w pamięci: poprawny nagłówek RIFF/WAVE, do 1 000 000 bajtów
 * i do 30 sekund.
 *
 * <p>Wymagania: US4, NFR-34, NFR-57</p>
 *
 * @since 0.1.0
 */
public final class ValidatedWav {

    /** Minimalny rozmiar nagłówka PCM WAV w bajtach. */
    public static final int HEADER_BYTES = 44;

    /** Surowe bajty nagrania do sprawdzenia. */
    private final byte[] raw;

    /**
     * Tworzy walidator dla surowych bajtów nagrania.
     *
     * @param raw Surowe bajty nagrania z żądania
     */
    public ValidatedWav(final byte[] raw) {
        this.raw = raw.clone();
    }

    /**
     * Sprawdza rozmiar, nagłówek PCM WAV oraz czas trwania i zwraca kopię bajtów.
     *
     * @return Bajty poprawnego nagrania WAV
     */
    public byte[] bytes() {
        if (this.raw.length > SpeechRecognition.MAX_BYTES) {
            throw new TooLargeBody("Nagranie przekracza limit 1 000 000 bajtów");
        }
        if (this.raw.length <= ValidatedWav.HEADER_BYTES) {
            throw new InvalidInput("Puste lub niepełne nagranie WAV");
        }
        final ByteBuffer buf = ByteBuffer.wrap(this.raw).order(ByteOrder.LITTLE_ENDIAN);
        final int rate = buf.getInt(28);
        if (!ValidatedWav.hasRiffMarkers(buf) || !ValidatedWav.hasPcmFormat(buf, rate)) {
            throw new InvalidInput("Niepoprawny format nagrania WAV");
        }
        final long payload = (long) this.raw.length - ValidatedWav.HEADER_BYTES;
        if (payload > (long) rate * SpeechRecognition.MAX_SECONDS) {
            throw new TooLargeBody("Nagranie przekracza limit 30 sekund");
        }
        return this.raw.clone();
    }

    private static boolean hasRiffMarkers(final ByteBuffer buf) {
        return buf.getInt(0) == 0x46464952
            && buf.getInt(8) == 0x45564157
            && buf.getInt(12) == 0x20746D66;
    }

    private static boolean hasPcmFormat(final ByteBuffer buf, final int rate) {
        return buf.getShort(20) == 1
            && rate > 0
            && buf.getInt(36) == 0x61746164;
    }
}
