/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection.application;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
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
                () -> this.mapper.writerFor(Result.class).writeValueAsString(
                    this.execute(operation, new Actor(author, role))
                )
            ),
            Result.class
        );
    }

    private Result execute(final Operation operation, final Actor actor) {
        Result result;
        try {
            result = new Result.Applied(
                this.writes.write(operation.edited(), operation.body(), actor)
            );
        } catch (final ConflictingState error) {
            result = new Result.Conflict(this.mapper.writeValueAsString(error.value()));
        } catch (final ForbiddenChange error) {
            result = SyncSubmissionOperations.rejected(Refusal.FORBIDDEN, error, null);
        } catch (final MissingResource error) {
            result = SyncSubmissionOperations.rejected(Refusal.MISSING, error, null);
        } catch (final InvalidInput error) {
            result = SyncSubmissionOperations.rejected(
                Refusal.INVALID, error, error.type().orElse(null)
            );
        }
        return result;
    }

    private static Result rejected(
        final Refusal refusal, final RuntimeException error, final @Nullable URI type
    ) {
        return new Result.Rejected(
            refusal, Objects.requireNonNullElse(error.getMessage(), ""), type
        );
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
     * Wynik operacji zgłoszenia, zapisywany przed zwróceniem odpowiedzi; rodzaj wyniku w
     * {@code outcome}.
     *
     * @since 0.1.0
     */
    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "outcome")
    @JsonSubTypes({
        @JsonSubTypes.Type(value = Result.Applied.class, name = "APPLIED"),
        @JsonSubTypes.Type(value = Result.Conflict.class, name = "CONFLICT"),
        @JsonSubTypes.Type(value = Result.Rejected.class, name = "REJECTED")
    })
    public sealed interface Result permits Result.Applied, Result.Conflict, Result.Rejected {

        /**
         * Zgłoszenie zapisane.
         *
         * @param submission Zgłoszenie po zapisie w JSON według schematu Submission
         * @since 0.1.0
         */
        record Applied(String submission) implements Result {
        }

        /**
         * Konflikt ze stanem na serwerze; nic nie zapisano.
         *
         * @param submission Zgłoszenie z serwera w JSON według schematu Submission
         * @since 0.1.0
         */
        record Conflict(String submission) implements Result {
        }

        /**
         * Odmowa zapisu.
         *
         * @param refusal Rodzaj odmowy
         * @param detail Opis odmowy
         * @param type Rodzaj błędu albo null, gdy domyślny
         * @since 0.1.0
         */
        @JsonInclude(JsonInclude.Include.NON_NULL)
        record Rejected(Refusal refusal, String detail, @Nullable URI type) implements Result {
        }
    }

    /**
     * Rodzaj odmowy zapisu zgłoszenia.
     *
     * @since 0.1.0
     */
    public enum Refusal {

        /** Konto nie może tej zmiany. */
        FORBIDDEN,
        /** Nie ma zgłoszenia. */
        MISSING,
        /** Treść albo miejsce zgłoszenia są niepoprawne. */
        INVALID
    }
}
