/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.review.web;

import io.github.dostepnykampus.barrier.submission.web.SubmissionResponse;
import io.github.dostepnykampus.shared.error.ConflictingState;
import java.net.URI;
import java.util.Map;

/**
 * Wzięcie albo decyzja o zgłoszeniu, któremu brakuje w magazynie zdjęcia z listy photoIds.
 * Odpowiedź 409 ma rodzaj {@link #TYPE} i bieżące zgłoszenie we właściwości
 * {@code serverSubmission}.
 *
 * <p>Wymagania: BR-7, BR-8</p>
 *
 * @since 0.1.0
 */
final class MissingPhotos extends ConflictingState {

    /** Rodzaj błędu w polu {@code type} odpowiedzi, jak w kontrakcie API. */
    static final URI TYPE = URI.create("urn:dostepny-kampus:brak-zdjecia");

    /** Identyfikator postaci serializowanej wyjątku. */
    private static final long serialVersionUID = 1L;

    /**
     * Tworzy konflikt brakującego zdjęcia.
     *
     * @param detail Opis dla klienta
     * @param current Bieżące zgłoszenie na serwerze
     */
    MissingPhotos(final String detail, final SubmissionResponse current) {
        super(detail, Map.entry("serverSubmission", current), MissingPhotos.TYPE);
    }
}
