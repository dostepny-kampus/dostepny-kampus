/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.web;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Dane tury dialogu tekstowego albo kontekst tury głosowej w {@code POST /voice/turns}.
 *
 * <p>Wymagania: US4.2, US19.1, NFR-57</p>
 *
 * @param sessionId Opcjonalny identyfikator bieżącej sesji rozmowy
 * @param text Treść wiadomości tekstowej; wymagana dla {@code application/json}
 * @param screenBuilding Opcjonalny symbol budynku otwartego na ekranie użytkownika
 * @param wantAudio Czy odpowiedź ma zawierać zsyntetyzowane audio WAV z Pipera
 * @since 0.1.0
 */
public record VoiceTurnRequest(
    @Nullable UUID sessionId,
    @Nullable String text,
    @Nullable String screenBuilding,
    @Nullable Boolean wantAudio
) {
}
