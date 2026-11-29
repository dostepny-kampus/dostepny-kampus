/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.submission.web;

import io.github.dostepnykampus.barrier.submission.CreateResult;
import io.github.dostepnykampus.barrier.submission.Reader;
import io.github.dostepnykampus.barrier.submission.application.SubmissionReading;
import io.github.dostepnykampus.shared.error.MissingResource;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Zgłoszenia barier: wysłanie nowego zgłoszenia, edycja
 * z kontrolą wersji i odczyt zgłoszenia nieprzyjętego przez autora i Weryfikatora.
 *
 * <p>Wymagania: US4, US7, BR-9, US8.3, BR-10, BR-6, BR-5</p>
 *
 * @since 0.1.0
 */
@RestController
public final class SubmissionsController {

    /**
     * Opis braku zgłoszenia w odpowiedzi 404.
     */
    private static final String MISSING = "Nie ma takiego zgłoszenia";

    /**
     * Zapis zgłoszeń.
     */
    private final SubmissionWrites writes;

    /**
     * Odczyt zgłoszeń.
     */
    private final SubmissionReading finder;

    SubmissionsController(
        final SubmissionWrites writes, final SubmissionReading finder
    ) {
        this.writes = writes;
        this.finder = finder;
    }

    /**
     * Zwraca zgłoszenie przyjęte każdemu, a pozostałe po logowaniu autorowi
     * i Weryfikatorowi. Kto zgłoszenia nie widzi, dostaje 404
     * jak przy jego braku.
     *
     * <p>Wymagania: BR-5, BR-6</p>
     *
     * @param id Identyfikator zgłoszenia
     * @param request Wejściowe żądanie z kontem i rolą czytelnika
     * @return Zgłoszenie widoczne dla czytelnika
     */
    @GetMapping("/submissions/{submissionId}")
    SubmissionResponse getSubmission(
        @PathVariable("submissionId") final UUID id, final HttpServletRequest request
    ) {
        return this.finder.visible(
            id,
            new Reader(
                Optional.ofNullable(request.getUserPrincipal()).map(Principal::getName).orElse(""),
                request.isUserInRole("VERIFIER")
            )
        ).map(SubmissionResponse::new)
            .orElseThrow(() -> new MissingResource(SubmissionsController.MISSING));
    }

    /**
     * Zapisuje nowe zgłoszenie; ponowne wysłanie tego samego id zwraca zapisane i nie tworzy
     * drugiego. Autorem zostaje konto z tokenu. Zgłoszenie inne niż szybkie i zmianę zgłoszenia
     * przyjętego składa tylko Zbierający, a zmianę cudzego zgłoszenia innego niż szybkie tylko
     * autor, chyba że zmiana oznacza „bariera usunięta”. Zmiana zgłoszenia, którego nie ma albo
     * którego składający nie widzi, daje 404, a widocznego, ale nieprzyjętego, 409 z nim.
     * Identyfikator zgłoszenia innej osoby daje 403 bez jego treści i niczego nie zapisuje.
     *
     * <p>Wymagania: BR-9, BR-3, US7, US17.2, US8.4, BR-18, BR-19, BR-5</p>
     *
     * @param body Zgłoszenie według schematu NewSubmission
     * @param account Zalogowane konto; jego nazwa to identyfikator z tokenu
     * @param request Wejściowe żądanie z rolami konta
     * @return Nowe zgłoszenie z kodem 201 albo zapisane wcześniej z kodem 200
     */
    @PostMapping("/submissions")
    ResponseEntity<SubmissionResponse> createSubmission(
        @RequestBody final NewSubmissionRequest body, final Principal account,
        final HttpServletRequest request
    ) {
        final CreateResult result = this.writes.create(
            body, account.getName(), request::isUserInRole
        );
        final HttpStatus status;
        if (result instanceof CreateResult.Created) {
            status = HttpStatus.CREATED;
        } else {
            status = HttpStatus.OK;
        }
        return ResponseEntity.status(status).body(new SubmissionResponse(result.submission()));
    }

    /**
     * Zapisuje edycję zgłoszenia, jeśli na serwerze jest ta sama wersja,
     * od której zaczęto edycję. Cudzego zgłoszenia
     * nie zmienia nikt poza autorem.
     *
     * <p>Wymagania: US8.3, US9.3, BR-10, BR-3</p>
     *
     * @param id Identyfikator zgłoszenia
     * @param body Edycja według schematu SubmissionUpdate
     * @param account Zalogowane konto; jego nazwa to identyfikator z tokenu
     * @return Zgłoszenie po edycji z kolejną wersją
     */
    @PutMapping("/submissions/{submissionId}")
    SubmissionResponse updateSubmission(
        @PathVariable("submissionId") final UUID id,
        @RequestBody final SubmissionUpdateRequest body, final Principal account
    ) {
        return this.writes.update(id, body, account.getName());
    }
}
