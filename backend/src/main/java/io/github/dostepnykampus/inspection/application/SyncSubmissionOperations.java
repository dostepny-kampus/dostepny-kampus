/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection.application;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.github.dostepnykampus.barrier.api.SyncedSubmissionWrites;
import io.github.dostepnykampus.barrier.api.SyncedSubmissionWrites.Actor;
import io.github.dostepnykampus.inspection.domain.SubmissionOperationResults;
import io.github.dostepnykampus.shared.error.ConflictingState;
import io.github.dostepnykampus.shared.error.ForbiddenChange;
import io.github.dostepnykampus.shared.error.InvalidInput;
import io.github.dostepnykampus.shared.error.MissingResource;
import java.net.URI;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Zapis operacji zgłoszenia razem z pierwszym wynikiem dla konta i identyfikatora.
 *
 * <p>Wymagania: BR-9, BR-10, US9.2</p>
 *
 * @since 0.1.0
 */
@Component
public class SyncSubmissionOperations {

    /** Zapis zgłoszeń. */
    private final SyncedSubmissionWrites writes;

    /** Rejestr wykonanych operacji. */
    private final SubmissionOperationResults results;

    /** Kodowanie wyniku. */
    private final JsonMapper mapper;

    SyncSubmissionOperations(
        final SyncedSubmissionWrites writes, final SubmissionOperationResults results,
        final JsonMapper mapper
    ) {
        this.writes = writes;
        this.results = results;
        this.mapper = mapper;
    }

    /**
     * Zwraca pierwszy wynik zapisu operacji dla konta.
     *
     * @param operation Operacja z paczki
     * @param author Identyfikator konta
     * @param role Sprawdza role konta
     * @return Wynik zapisu, konflikt lub odmowa
     */
    @Transactional
    public Result apply(
        final Operation operation, final String author, final Predicate<String> role
    ) {
        return this.mapper.readValue(
            this.results.first(
                author, operation.id(),
                () -> this.mapper.writeValueAsString(
                    this.execute(operation, new Actor(author, role))
                )
            ),
            Result.class
        );
    }

    private Result execute(final Operation operation, final Actor actor) {
        Result result;
        try {
            result = new Result(
                this.writes.write(operation.edited(), operation.body(), actor), 200, null, null
            );
        } catch (final ConflictingState error) {
            result = new Result(
                this.mapper.writeValueAsString(error.value()), 409, null, null
            );
        } catch (final ForbiddenChange error) {
            result = new Result(null, 403, error.getMessage(), null);
        } catch (final MissingResource error) {
            result = new Result(null, 404, error.getMessage(), null);
        } catch (final InvalidInput error) {
            result = new Result(
                null, 400, error.getMessage(), error.type().orElse(null)
            );
        }
        return result;
    }

    /**
     * Zmiana zgłoszenia z paczki.
     *
     * @param id Identyfikator operacji
     * @param create Czy chodzi o utworzenie
     * @param submissionId Identyfikator edytowanego zgłoszenia albo null
     * @param body Treść zmiany w JSON
     * @since 0.1.0
     */
    public record Operation(UUID id, boolean create, @Nullable String submissionId, String body) {

        @Nullable UUID edited() {
            @Nullable UUID target = null;
            if (!this.create) {
                try {
                    target = UUID.fromString(Objects.requireNonNullElse(this.submissionId, ""));
                } catch (final IllegalArgumentException error) {
                    throw new InvalidInput("Niepoprawny identyfikator w polu submissionId", error);
                }
            }
            return target;
        }
    }

    /**
     * Wynik do zapisania przed zwróceniem odpowiedzi.
     *
     * @param submission Zgłoszenie w JSON po zapisie albo w konflikcie, poza tym null
     * @param status Kod odpowiadający wynikowi zapisu
     * @param detail Opis odmowy albo null
     * @param type Rodzaj błędu albo null, gdy domyślny
     * @since 0.1.0
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Result(
        @Nullable String submission, int status, @Nullable String detail, @Nullable URI type
    ) {
    }
}
