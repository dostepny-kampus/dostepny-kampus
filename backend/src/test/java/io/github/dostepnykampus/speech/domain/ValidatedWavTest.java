/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.speech.domain;

import io.github.dostepnykampus.shared.error.InvalidInput;
import io.github.dostepnykampus.shared.error.TooLargeBody;
import io.github.dostepnykampus.speech.WavSample;
import io.github.dostepnykampus.speech.api.AsrOutcome;
import io.github.dostepnykampus.speech.api.SpeechRecognition;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Testy walidacji nagłówka i limitów nagrania WAV ({@link ValidatedWav}) oraz {@link AsrOutcome}.
 *
 * @since 0.1.0
 */
final class ValidatedWavTest {

    /** Przepływność PCM 16 kHz, 16-bit, mono (bajtów na sekundę). */
    private static final int PCM_RATE = 32_000;

    @Test
    void acceptsValidWavAtExactLimits() {
        final byte[] max = new WavSample(
            48_000, SpeechRecognition.MAX_BYTES - ValidatedWav.HEADER_BYTES
        ).bytes();
        final byte[] full = new WavSample(
            ValidatedWavTest.PCM_RATE,
            ValidatedWavTest.PCM_RATE * (int) SpeechRecognition.MAX_SECONDS
        ).bytes();
        Assertions.assertEquals(
            SpeechRecognition.MAX_BYTES + full.length,
            new ValidatedWav(max).bytes().length + new ValidatedWav(full).bytes().length,
            "Poprawne nagranie w limicie rozmiaru i 30 s powinno zostać przyjęte"
        );
    }

    @Test
    void rejectsBlankTranscribedText() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new AsrOutcome.Transcribed("   ", 0.9d, 0.1d),
            "Pusty tekst w AsrOutcome.Transcribed powinien rzucić błąd"
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tooLargeCases")
    void rejectsWavExceedingSizeOrDuration(final String label, final byte[] wav) {
        Assertions.assertThrows(
            TooLargeBody.class,
            () -> new ValidatedWav(wav).bytes(),
            String.format("Przypadek „%s” nie rzucił TooLargeBody", label)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidHeaderCases")
    void rejectsMalformedOrEmptyWav(final String label, final byte[] wav) {
        Assertions.assertThrows(
            InvalidInput.class,
            () -> new ValidatedWav(wav).bytes(),
            String.format("Przypadek „%s” nie rzucił InvalidInput", label)
        );
    }

    private static Stream<Arguments> tooLargeCases() {
        return Stream.of(
            Arguments.of(
                "ponad 1 MB",
                new byte[SpeechRecognition.MAX_BYTES + 1]
            ),
            Arguments.of(
                "ponad 30 s przy niskiej przepływności",
                new WavSample(16_000, 16_000 * 30 + 1).bytes()
            )
        );
    }

    private static Stream<Arguments> invalidHeaderCases() {
        return Stream.of(
            Arguments.of("puste", new byte[0]),
            Arguments.of("sam nagłówek 44 bajty", new WavSample(32_000, 0).bytes()),
            Arguments.of("zły RIFF", ValidatedWavTest.corrupt(0, 0)),
            Arguments.of("złe WAVE", ValidatedWavTest.corrupt(8, 0)),
            Arguments.of("złe fmt", ValidatedWavTest.corrupt(12, 0)),
            Arguments.of("format nie-PCM", ValidatedWavTest.corruptShort(20, (short) 3)),
            Arguments.of("zerowy byteRate", ValidatedWavTest.corrupt(28, 0)),
            Arguments.of("ujemny byteRate", ValidatedWavTest.corrupt(28, -1)),
            Arguments.of("złe data", ValidatedWavTest.corrupt(36, 0))
        );
    }

    private static byte[] corrupt(final int offset, final int value) {
        final byte[] wav = new WavSample(ValidatedWavTest.PCM_RATE, 32).bytes();
        ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN).putInt(offset, value);
        return wav;
    }

    private static byte[] corruptShort(final int offset, final short value) {
        final byte[] wav = new WavSample(ValidatedWavTest.PCM_RATE, 32).bytes();
        ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN).putShort(offset, value);
        return wav;
    }
}
