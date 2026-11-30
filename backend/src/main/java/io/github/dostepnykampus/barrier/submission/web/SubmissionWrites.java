/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier.submission.web;

import io.github.dostepnykampus.barrier.api.SyncedSubmissionWrites;
import io.github.dostepnykampus.barrier.submission.AuthorRole;
import io.github.dostepnykampus.barrier.submission.CreateResult;
import io.github.dostepnykampus.barrier.submission.EditResult;
import io.github.dostepnykampus.barrier.submission.Reader;
import io.github.dostepnykampus.barrier.submission.application.SubmissionReading;
import io.github.dostepnykampus.barrier.submission.application.SubmissionService;
import io.github.dostepnykampus.barrier.submission.content.EntrancePlaces;
import io.github.dostepnykampus.shared.error.ConflictingState;
import io.github.dostepnykampus.shared.error.ForbiddenChange;
import io.github.dostepnykampus.shared.error.InvalidInput;
import io.github.dostepnykampus.shared.error.MissingResource;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Wspólna obsługa zapisu zgłoszenia z żądania HTTP lub z paczki.
 *
 * <p>Wymagania: BR-9, BR-10, US8.3</p>
 *
 * @since 0.1.0
 */
@Component
final class SubmissionWrites implements SyncedSubmissionWrites {

    /** Zapis zgłoszeń. */
    private final SubmissionService service;

    /** Widoczność i autorstwo zgłoszeń. */
    private final SubmissionReading finder;

    /** Miejsca znanych wejść. */
    private final EntrancePlaces entrances;

    /** Wiązanie ciał żądań i odpowiedzi. */
    private final JsonMapper mapper;

    SubmissionWrites(
        final SubmissionService service, final SubmissionReading finder,
        final EntrancePlaces entrances, final JsonMapper mapper
    ) {
        this.service = service;
        this.finder = finder;
        this.entrances = entrances;
        this.mapper = mapper;
    }

    @Override
    public JsonNode create(
        final JsonNode body, final String author, final Predicate<String> role
    ) {
        return this.mapper.valueToTree(new SubmissionResponse(
            this.create(this.read(body, NewSubmissionRequest.class), author, role)
                .submission()
        ));
    }

    @Override
    public JsonNode update(
        final UUID id, final JsonNode body, final String author, final Predicate<String> role
    ) {
        if (!role.test("COLLECTOR")) {
            throw new ForbiddenChange("Edycja zgłoszenia wymaga roli Zbierającego");
        }
        return this.mapper.valueToTree(
            this.update(id, this.read(body, SubmissionUpdateRequest.class), author)
        );
    }

    CreateResult create(
        final NewSubmissionRequest body, final String author, final Predicate<String> role
    ) {
        if (body.content().forCollector() && !role.test("COLLECTOR")) {
            throw new ForbiddenChange("To zgłoszenie składa tylko Zbierający");
        }
        body.checkReplaced(
            this.finder, new Reader(author, role.test("VERIFIER"))
        );
        if (body.content().ordinaryChange()
            .filter(replaced -> this.finder.authorOnly(replaced, author)).isPresent()) {
            throw new ForbiddenChange("Zwykłą zmianę tego zgłoszenia składa tylko jego autor");
        }
        return this.service.create(
            body.toCommand(author, SubmissionWrites.roles(role), this.entrances)
        );
    }

    SubmissionResponse update(
        final UUID id, final SubmissionUpdateRequest body, final String author
    ) {
        if (this.finder.foreign(id, author)) {
            throw new ForbiddenChange("Zgłoszenie zmienia tylko jego autor");
        }
        return switch (this.service.update(body.toCommand(id, this.entrances))) {
            case EditResult.Saved saved -> new SubmissionResponse(saved.submission());
            case EditResult.Conflict conflict -> throw new ConflictingState(
                "Na serwerze jest inna wersja zgłoszenia albo jego status nie pozwala na zmianę",
                "serverSubmission",
                new SubmissionResponse(conflict.current())
            );
            case EditResult.Missing _ -> throw new MissingResource("Nie ma takiego zgłoszenia");
            case null -> throw new IllegalStateException("Brak wyniku edycji zgłoszenia");
        };
    }

    private <T> T read(final JsonNode body, final Class<T> type) {
        try {
            return this.mapper.treeToValue(body, type);
        } catch (final JacksonException error) {
            throw new InvalidInput("Pole operacji ma niepoprawną wartość", error);
        }
    }

    private static Set<AuthorRole> roles(final Predicate<String> allowed) {
        return Arrays.stream(AuthorRole.values())
            .filter(role -> role == AuthorRole.VISITOR || allowed.test(role.name()))
            .collect(Collectors.toUnmodifiableSet());
    }
}
