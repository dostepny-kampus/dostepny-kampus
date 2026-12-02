/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.web;

import io.github.dostepnykampus.dialogue.application.DialogueService;
import io.github.dostepnykampus.dialogue.application.TurnCommand;
import io.github.dostepnykampus.dialogue.application.TurnSource;
import io.github.dostepnykampus.shared.error.InvalidInput;
import io.github.dostepnykampus.shared.error.TooLargeBody;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Cienki kontroler HTTP punktów {@code POST /voice/turns}, {@code GET /voice/turns/current}
 * oraz {@code DELETE /voice/turns/current}; nie zawiera logiki domenowej dialogu.
 *
 * <p>Wymagania: US4.2, US4.3, US19.1, NFR-33, NFR-34, NFR-57</p>
 *
 * @since 0.1.0
 */
@RestController
public final class VoiceTurnsController {

    /** Twardy limit rozmiaru nagrania WAV w bajtach (60 s 16 kHz PCM 16-bit mono). */
    private static final int MAX_AUDIO_BYTES = 2_000_000;

    /** Serwis orkiestrujący silnik dialogu. */
    private final DialogueService dialogue;

    /**
     * Tworzy kontroler tur dialogu.
     *
     * @param dialogue Serwis orkiestrujący tury rozmowy
     */
    VoiceTurnsController(final DialogueService dialogue) {
        this.dialogue = dialogue;
    }

    @PostMapping(
        value = "/voice/turns",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    VoiceTurnResponse textTurn(
        @RequestBody final VoiceTurnRequest body,
        @AuthenticationPrincipal final @Nullable Jwt jwt
    ) {
        return VoiceTurnResponse.from(
            this.dialogue.process(VoiceTurnsController.textCommand(body, jwt))
        );
    }

    @PostMapping(
        value = "/voice/turns",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    VoiceTurnResponse audioTurn(
        @RequestPart("audio") final MultipartFile audio,
        @RequestPart(name = "context", required = false) final @Nullable VoiceTurnRequest context,
        @AuthenticationPrincipal final @Nullable Jwt jwt
    ) throws IOException {
        return VoiceTurnResponse.from(
            this.dialogue.process(VoiceTurnsController.audioCommand(audio, context, jwt))
        );
    }

    @GetMapping(value = "/voice/turns/current", produces = MediaType.APPLICATION_JSON_VALUE)
    DialogueHistoryResponse current(@AuthenticationPrincipal final @Nullable Jwt jwt) {
        return this.dialogue.current(VoiceTurnsController.owner(jwt))
            .map(DialogueHistoryResponse::from)
            .orElseGet(DialogueHistoryResponse::empty);
    }

    @DeleteMapping("/voice/turns/current")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reset(@AuthenticationPrincipal final @Nullable Jwt jwt) {
        this.dialogue.reset(VoiceTurnsController.owner(jwt));
    }

    private static TurnCommand textCommand(
        final VoiceTurnRequest body, final @Nullable Jwt jwt
    ) {
        if (body.text() == null || body.text().isBlank()) {
            throw new InvalidInput("Brak tekstu wypowiedzi");
        }
        return new TurnCommand(
            Objects.requireNonNullElseGet(body.sessionId(), UUID::randomUUID),
            VoiceTurnsController.owner(jwt),
            jwt != null,
            Objects.requireNonNullElse(body.screenBuilding(), ""),
            Boolean.TRUE.equals(body.wantAudio()),
            new TurnSource.Text(body.text())
        );
    }

    private static TurnCommand audioCommand(
        final MultipartFile audio, final @Nullable VoiceTurnRequest context, final @Nullable Jwt jwt
    ) throws IOException {
        final VoiceTurnRequest ctx = Objects.requireNonNullElseGet(
            context, () -> new VoiceTurnRequest(null, null, null, Boolean.TRUE)
        );
        return new TurnCommand(
            Objects.requireNonNullElseGet(ctx.sessionId(), UUID::randomUUID),
            VoiceTurnsController.owner(jwt),
            jwt != null,
            Objects.requireNonNullElse(ctx.screenBuilding(), ""),
            !Boolean.FALSE.equals(ctx.wantAudio()),
            new TurnSource.Audio(VoiceTurnsController.readBounded(audio))
        );
    }

    private static byte[] readBounded(final MultipartFile audio) throws IOException {
        if (audio.getSize() > VoiceTurnsController.MAX_AUDIO_BYTES) {
            throw new TooLargeBody("Nagranie przekracza limit 2 000 000 bajtów");
        }
        try (InputStream stream = audio.getInputStream()) {
            final byte[] bytes = stream.readNBytes(VoiceTurnsController.MAX_AUDIO_BYTES + 1);
            if (bytes.length > VoiceTurnsController.MAX_AUDIO_BYTES) {
                throw new TooLargeBody("Nagranie przekracza limit 2 000 000 bajtów");
            }
            return bytes;
        }
    }

    private static String owner(final @Nullable Jwt jwt) {
        final String result;
        if (jwt == null || jwt.getSubject() == null) {
            result = "";
        } else {
            result = jwt.getSubject();
        }
        return result;
    }
}
