/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.review.web;

import io.github.dostepnykampus.barrier.review.application.ReviewConflict;
import io.github.dostepnykampus.barrier.review.application.ReviewQueue;
import io.github.dostepnykampus.barrier.review.application.SubmissionReview;
import io.github.dostepnykampus.barrier.submission.EditResult;
import io.github.dostepnykampus.barrier.submission.web.SubmissionResponse;
import io.github.dostepnykampus.shared.error.ConflictingState;
import io.github.dostepnykampus.shared.error.MissingResource;
import java.security.Principal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Weryfikacja zgłoszeń: kolejka weryfikacji, podobne zgłoszenia, wzięcie do weryfikacji
 * i decyzja Weryfikatora. Reguły sprawdzają usługi; kontroler zamienia żądanie na polecenie,
 * a wynik albo wyjątek na odpowiedź.
 *
 * <p>Wymagania: US10.1, US10.3, US10.4, US10.5, US10.7, BR-3, BR-4, BR-5, BR-7, BR-11, BR-16</p>
 *
 * @since 0.1.0
 */
@RestController
public final class ReviewController {

    /** Wzięcie zgłoszenia i zapis decyzji. */
    private final SubmissionReview review;

    /** Kolejka weryfikacji, autorzy zgłoszeń i podobne zgłoszenia. */
    private final ReviewQueue queue;

    ReviewController(final SubmissionReview review, final ReviewQueue queue) {
        this.review = review;
        this.queue = queue;
    }

    /**
     * Zwraca kolejkę zgłoszeń do weryfikacji przez zalogowanego Weryfikatora,
     * od najdawniej wysłanego: zgłoszenia „wysłane” innych osób oraz „w weryfikacji”
     * wzięte przez tego Weryfikatora, z kompletem zdjęć w magazynie.
     *
     * <p>Wymagania: US10.4, US10.5, US10.7, BR-4, BR-7, BR-11</p>
     *
     * @param account Zalogowany Weryfikator
     * @return Zgłoszenia w kolejce od najstarszego
     */
    @GetMapping("/review/queue")
    List<ReviewedSubmissionResponse> listReviewQueue(final Principal account) {
        return this.queue.forReviewer(account.getName()).stream()
            .map(ReviewedSubmissionResponse::new)
            .toList();
    }

    /**
     * Zwraca zgłoszenia podobne do danego w promieniu 10 m, z każdego piętra.
     * Sprawdzane zgłoszenie może mieć dowolny status; jego brak daje 404.
     *
     * <p>Wymagania: US10.1, BR-13</p>
     *
     * @param id Identyfikator sprawdzanego zgłoszenia
     * @return Podobne zgłoszenia od najbliższego
     */
    @GetMapping("/submissions/{submissionId}/similar")
    List<SimilarSubmissionResponse> listSimilarSubmissions(
        @PathVariable("submissionId") final UUID id
    ) {
        return this.queue.similar(id).stream().map(SimilarSubmissionResponse::new).toList();
    }

    /**
     * Bierze zgłoszenie „wysłane” do weryfikacji; wzięte już przez tego Weryfikatora
     * zostaje bez zmiany. Własne zgłoszenie daje 403, wzięte przez innego
     * Weryfikatora, rozstrzygnięte albo bez wszystkich zdjęć w magazynie 409.
     *
     * <p>Wymagania: US10.4, BR-4, BR-11, BR-7</p>
     *
     * @param id Identyfikator zgłoszenia
     * @param account Zalogowany Weryfikator
     * @return Zgłoszenie w weryfikacji
     */
    @PostMapping("/submissions/{submissionId}/claim")
    ReviewedSubmissionResponse claimSubmission(
        @PathVariable("submissionId") final UUID id, final Principal account
    ) {
        return this.saved(() -> this.review.claim(id, account.getName()));
    }

    /**
     * Przyjmuje albo odrzuca zgłoszenie wzięte przez Weryfikatora. Własne zgłoszenie
     * i wzięte przez innego Weryfikatora albo przez nikogo dają 403, inna wersja
     * niż aktualna, status po rozstrzygnięciu albo brak zdjęcia w magazynie 409 z wersją
     * serwera.
     *
     * <p>Wymagania: US10, US10.3, BR-4, BR-11, BR-3, BR-14, BR-16, BR-7</p>
     *
     * @param id Identyfikator zgłoszenia
     * @param body Decyzja według schematu ReviewDecision
     * @param account Zalogowany Weryfikator
     * @return Zgłoszenie po decyzji
     */
    @PostMapping("/submissions/{submissionId}/review")
    ReviewedSubmissionResponse reviewSubmission(
        @PathVariable("submissionId") final UUID id,
        @RequestBody final ReviewRequest body, final Principal account
    ) {
        return this.saved(
            () -> this.review.decide(body.toDecision(id, account.getName()))
        );
    }

    private ReviewedSubmissionResponse saved(final Supplier<EditResult> operation) {
        final EditResult result;
        try {
            result = operation.get();
        } catch (final ReviewConflict refused) {
            final String detail = Objects.requireNonNull(refused.getMessage());
            final SubmissionResponse current = new SubmissionResponse(refused.current());
            final ConflictingState conflict;
            if (refused.missingPhotos()) {
                conflict = new MissingPhotos(detail, current);
            } else {
                conflict = new ConflictingState(detail, "serverSubmission", current);
            }
            conflict.initCause(refused);
            throw conflict;
        }
        return switch (result) {
            case EditResult.Saved saved -> new ReviewedSubmissionResponse(
                this.queue.reviewed(saved.submission())
            );
            case EditResult.Conflict conflict -> throw new ConflictingState(
                "Na serwerze jest inna wersja zgłoszenia albo jego status nie pozwala na decyzję",
                "serverSubmission",
                new SubmissionResponse(conflict.current())
            );
            case EditResult.Missing _ -> throw new MissingResource("Nie ma takiego zgłoszenia");
            case null -> throw new IllegalStateException("Brak wyniku decyzji o zgłoszeniu");
        };
    }
}
