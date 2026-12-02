/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.github.dostepnykampus.dialogue.domain.DialogSession;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Historia bieżącej rozmowy zwracana przez {@code GET /voice/turns/current}.
 *
 * <p>Wymagania: US4.2, NFR-57</p>
 *
 * @param sessionId Identyfikator aktywnej sesji albo brak, gdy nie ma otwartej rozmowy
 * @param exchanges Kolejne pary wypowiedzi użytkownika i odpowiedzi asystenta
 * @since 0.1.0
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DialogueHistoryResponse(
    @Nullable UUID sessionId,
    List<DialogueHistoryResponse.Exchange> exchanges
) {

    static DialogueHistoryResponse from(final DialogSession session) {
        return new DialogueHistoryResponse(
            session.id(),
            session.history().stream()
                .map(item -> new DialogueHistoryResponse.Exchange(item.user(), item.reply()))
                .toList()
        );
    }

    static DialogueHistoryResponse empty() {
        return new DialogueHistoryResponse(null, List.of());
    }

    /**
     * Pojedyncza wymiana w bieżącej rozmowie.
     *
     * @param user Tekst wypowiedzi użytkownika
     * @param reply Odpowiedź tekstowa asystenta
     * @since 0.1.0
     */
    public record Exchange(String user, String reply) {
    }
}
