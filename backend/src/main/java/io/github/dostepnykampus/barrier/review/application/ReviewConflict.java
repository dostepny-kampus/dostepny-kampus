/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.review.application;

import io.github.dostepnykampus.barrier.submission.Submission;

/**
 * Stan zgłoszenia nie pozwala na wzięcie albo decyzję: brak zdjęcia w magazynie albo
 * nieaktualna zmiana oznaczenia wejścia. Niesie zgłoszenie sprzed operacji.
 *
 * <p>Wymagania: BR-7, BR-23, BR-24</p>
 *
 * @since 0.1.0
 */
public final class ReviewConflict extends RuntimeException {

    /** Identyfikator postaci serializowanej wyjątku. */
    private static final long serialVersionUID = 1L;

    /** Zgłoszenie sprzed operacji. */
    private final transient Submission state;

    /** Czy powodem jest brak zdjęcia w magazynie. */
    private final boolean photos;

    /**
     * Konflikt z opisem dla klienta.
     *
     * @param detail Opis konfliktu dla klienta
     * @param state Zgłoszenie sprzed operacji
     */
    ReviewConflict(final String detail, final Submission state) {
        this(detail, state, false);
    }

    private ReviewConflict(final String detail, final Submission state, final boolean photos) {
        super(detail);
        this.state = state;
        this.photos = photos;
    }

    /**
     * Konflikt z powodu brakującego w magazynie zdjęcia z listy photoIds.
     *
     * @param state Zgłoszenie sprzed operacji
     * @return Konflikt, dla którego {@link #missingPhotos()} daje {@code true}
     */
    static ReviewConflict photosMissing(final Submission state) {
        return new ReviewConflict("Serwer nie ma jeszcze wszystkich zdjęć zgłoszenia", state, true);
    }

    /**
     * Czy powodem jest brak zdjęcia w magazynie.
     *
     * @return {@code true}, gdy w magazynie brakuje zdjęcia zgłoszenia
     */
    public boolean missingPhotos() {
        return this.photos;
    }

    /**
     * Zgłoszenie sprzed operacji.
     *
     * @return Bieżące zgłoszenie na serwerze
     */
    public Submission current() {
        return this.state;
    }
}
