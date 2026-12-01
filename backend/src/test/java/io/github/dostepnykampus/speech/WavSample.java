/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech;

import io.github.dostepnykampus.speech.domain.ValidatedWav;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Generator poprawnych nagrań PCM WAV na potrzeby testów modułu mowy.
 *
 * @since 0.1.0
 */
public final class WavSample {

    /** Przepływność w bajtach na sekundę. */
    private final int rate;

    /** Rozmiar danych audio w bajtach. */
    private final int size;

    /**
     * Tworzy opis próbki WAV.
     *
     * @param rate Przepływność w bajtach na sekundę
     * @param size Liczba bajtów danych audio
     */
    public WavSample(final int rate, final int size) {
        this.rate = rate;
        this.size = size;
    }

    /**
     * Buduje kompletne nagranie PCM WAV w pamięci.
     *
     * @return Bajty poprawnego nagrania WAV
     */
    public byte[] bytes() {
        final byte[] out = new byte[ValidatedWav.HEADER_BYTES + this.size];
        final ByteBuffer buf = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(0, 0x46464952);
        buf.putInt(4, out.length - 8);
        buf.putInt(8, 0x45564157);
        buf.putInt(12, 0x20746D66);
        buf.putInt(16, 16);
        buf.putShort(20, (short) 1);
        buf.putShort(22, (short) 1);
        buf.putInt(24, this.rate / 2);
        buf.putInt(28, this.rate);
        buf.putShort(32, (short) 2);
        buf.putShort(34, (short) 16);
        buf.putInt(36, 0x61746164);
        buf.putInt(40, this.size);
        return out;
    }
}
