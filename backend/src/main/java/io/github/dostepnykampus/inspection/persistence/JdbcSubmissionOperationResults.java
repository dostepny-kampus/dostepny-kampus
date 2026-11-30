/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection.persistence;

import io.github.dostepnykampus.inspection.domain.SubmissionOperationResults;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rejestr wyników operacji zgłoszeń w PostgreSQL.
 *
 * @since 0.1.0
 */
@Component
public class JdbcSubmissionOperationResults implements SubmissionOperationResults {

    /** Dostęp do rejestru. */
    private final JdbcClient jdbc;

    JdbcSubmissionOperationResults(final JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Rezerwuje identyfikator i zapisuje pierwszy wynik razem ze skutkami operacji.
     * Ponowienie odczytuje zatwierdzony wynik dla tego samego konta.
     *
     * @param author Identyfikator konta
     * @param id Identyfikator operacji
     * @param write Operacja zapisu zwracająca wynik w JSON
     * @return Pierwszy wynik w JSON
     */
    @Override
    @Transactional
    public String first(final String author, final UUID id, final Supplier<String> write) {
        final int inserted = this.jdbc.sql(
            """
            INSERT INTO sync_submission_operations (author, operation_id)
            VALUES (:author, :id) ON CONFLICT DO NOTHING
            """
        ).param("author", author).param("id", id).update();
        final String result;
        if (inserted == 0) {
            result = this.jdbc.sql(
                """
                SELECT result FROM sync_submission_operations
                WHERE author = :author AND operation_id = :id
                """
            ).param("author", author).param("id", id).query(String.class).single();
        } else {
            result = write.get();
            this.jdbc.sql(
                """
                UPDATE sync_submission_operations SET result = CAST(:result AS JSONB)
                WHERE author = :author AND operation_id = :id
                """
            ).param("author", author).param("id", id)
                .param("result", result).update();
        }
        return result;
    }
}
