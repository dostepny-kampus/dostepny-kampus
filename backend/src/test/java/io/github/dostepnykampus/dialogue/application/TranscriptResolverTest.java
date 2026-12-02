/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.application;

import io.github.dostepnykampus.shared.error.ServiceUnavailable;
import io.github.dostepnykampus.speech.api.AsrOutcome;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy rozwiązywania transkrypcji z tekstu i nagrania WAV ({@link TranscriptResolver}).
 *
 * @since 0.1.0
 */
final class TranscriptResolverTest {

    @Test
    void resolvesTextAudioSilenceAndThrowsOnUnavailableSpeech() {
        final TranscriptResolver speech = new TranscriptResolver(
            wav -> new AsrOutcome.Transcribed("Wejście C-13", 0.91d, 0.05d)
        );
        final TranscriptResolver silent = new TranscriptResolver(wav -> new AsrOutcome.Silence());
        Assertions.assertEquals(
            List.of("Sala 329", 1.0d, "Wejście C-13", 0.91d, "", 0.0d, true),
            List.of(
                speech.resolve(new TurnSource.Text("Sala 329")).text(),
                speech.resolve(new TurnSource.Text("Sala 329")).confidence(),
                speech.resolve(new TurnSource.Audio(new byte[] {1, 2})).text(),
                speech.resolve(new TurnSource.Audio(new byte[] {1, 2})).confidence(),
                silent.resolve(new TurnSource.Audio(new byte[] {1})).text(),
                silent.resolve(new TurnSource.Audio(new byte[] {1})).confidence(),
                TranscriptResolverTest.isUnavailable(
                    new TranscriptResolver(wav -> new AsrOutcome.Unavailable("brak usługi"))
                )
            ),
            "Resolver powinien obsłużyć tekst, transkrypcję, ciszę i niedostępność ASR"
        );
    }

    private static boolean isUnavailable(final TranscriptResolver resolver) {
        boolean thrown = false;
        try {
            resolver.resolve(new TurnSource.Audio(new byte[] {1}));
        } catch (final ServiceUnavailable expected) {
            thrown = true;
        }
        return thrown;
    }
}
