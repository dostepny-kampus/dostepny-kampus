/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.shared.error;

import org.jspecify.annotations.Nullable;

/**
 * Zewnętrzna usługa nie odpowiada lub przekroczyła limit czasu (503 z opisem w {@code detail}).
 *
 * @since 0.1.0
 */
public final class ServiceUnavailable extends RuntimeException {

    /** Wersja postaci serializowanej. */
    private static final long serialVersionUID = 1L;

    /**
     * Niedostępność usługi z opisem dla klienta.
     *
     * @param detail Opis błędu bez danych wrażliwych
     */
    public ServiceUnavailable(final String detail) {
        this(detail, null);
    }

    /**
     * Niedostępność usługi z opisem dla klienta i przyczyną.
     *
     * @param detail Opis błędu bez danych wrażliwych
     * @param cause Pierwotny błąd połączenia albo null
     */
    public ServiceUnavailable(final String detail, final @Nullable Throwable cause) {
        super(detail, cause);
    }
}
