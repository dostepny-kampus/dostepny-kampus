/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection.web;

import io.github.dostepnykampus.barrier.api.SyncedSubmissionWrites;
import io.github.dostepnykampus.barrier.api.SyncedSubmissionWrites.Actor;
import io.github.dostepnykampus.inspection.domain.SubmissionOperationResults;
import io.github.dostepnykampus.inspection.json.SyncOperationJson;
import io.github.dostepnykampus.shared.error.ConflictingState;
import io.github.dostepnykampus.shared.error.ForbiddenChange;
import io.github.dostepnykampus.shared.error.InvalidInput;
import io.github.dostepnykampus.shared.error.MissingResource;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Zapis operacji zgłoszenia razem z pierwszym wynikiem dla konta i identyfikatora.
 *
 * <p>Wymagania: BR-9, BR-10, US9.2</p>
 *
 * @since 0.1.0
 */
@Component
final class SyncSubmissionOperations {

    /** Zapis zgłoszeń. */
    private final SyncedSubmissionWrites writes;

    /** Rejestr wykonanych operacji. */
    private final SubmissionOperationResults results;

    /** Zapis wyniku w formacie odpowiedzi. */
    private final JsonMapper mapper;

    SyncSubmissionOperations(
        final SyncedSubmissionWrites writes, final SubmissionOperationResults results,
        final JsonMapper mapper
    ) {
        this.writes = writes;
        this.results = results;
        this.mapper = mapper;
    }

    SyncResultResponse apply(
        final SyncOperationJson operation, final String author, final Predicate<String> role
    ) {
        final Actor actor = new Actor(author, role);
        return this.mapper.readValue(
            this.results.first(
                author, operation.operation(),
                () -> this.mapper.writeValueAsString(this.execute(operation, actor))
            ),
            SyncResultResponse.class
        );
    }

    private SyncResultResponse execute(final SyncOperationJson operation, final Actor actor) {
        final UUID id = operation.operation();
        SyncResultResponse result;
        try {
            final JsonNode submission;
            if ("CREATE_SUBMISSION".equals(operation.type())) {
                submission = this.writes.create(
                    SyncSubmissionOperations.required(operation.newSubmission()), actor
                );
            } else {
                submission = this.writes.update(
                    operation.edited(),
                    SyncSubmissionOperations.required(operation.submissionUpdate()), actor
                );
            }
            result = new SyncResultResponse(id, "APPLIED", submission, null);
        } catch (final ConflictingState error) {
            result = new SyncResultResponse(
                id, "CONFLICT", this.mapper.valueToTree(error.value()), null
            );
        } catch (final ForbiddenChange error) {
            result = SyncResultResponse.rejected(
                id, HttpStatus.FORBIDDEN, Objects.requireNonNull(error.getMessage())
            );
        } catch (final MissingResource error) {
            result = SyncResultResponse.rejected(
                id, HttpStatus.NOT_FOUND, Objects.requireNonNull(error.getMessage())
            );
        } catch (final InvalidInput error) {
            result = SyncResultResponse.invalid(id, error);
        }
        return result;
    }

    private static JsonNode required(final @Nullable JsonNode node) {
        if (node == null || !node.isObject()) {
            throw new InvalidInput("Operacja wymaga treści zgłoszenia");
        }
        return node;
    }
}
