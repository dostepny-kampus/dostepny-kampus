/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.identity.web;

import java.util.List;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Ustawienia limitów żądań {@code dk.rate-limit}: bez logowania na adres i wszystkich na konto.
 * Limit mniejszy niż 1 kończy się wyjątkiem IllegalArgumentException; brak listy adresów bez
 * limitu znaczy listę pustą.
 *
 * <p>Wymagania: NFR-34</p>
 *
 * @param publicPerMinute Największa liczba żądań bez logowania z jednego adresu na minutę
 * @param writesPerMinute Największa liczba wszystkich żądań zalogowanego konta na minutę
 * @param exempt Adresy klientów bez limitu, np. adres monitoringu
 * @since 0.1.0
 */
@ConfigurationProperties("dk.rate-limit")
public record RateLimitSettings(int publicPerMinute, int writesPerMinute, List<String> exempt) {

    /**
     * Sprawdza limity i kopiuje listę adresów.
     */
    public RateLimitSettings {
        if (publicPerMinute < 1) {
            throw new IllegalArgumentException(
                "dk.rate-limit.public-per-minute: limit mniejszy niż 1: %d".formatted(publicPerMinute)
            );
        }
        if (writesPerMinute < 1) {
            throw new IllegalArgumentException(
                "dk.rate-limit.writes-per-minute: limit mniejszy niż 1: %d".formatted(writesPerMinute)
            );
        }
        exempt = List.copyOf(Objects.requireNonNullElse(exempt, List.of()));
    }
}
