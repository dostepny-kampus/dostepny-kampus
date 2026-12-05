/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Spójność plików realmu Keycloaka dla środowiska lokalnego i produkcyjnego.
 *
 * <p>Wymagania: NFR-32, NFR-42, NFR-15</p>
 *
 * @since 0.1.0
 */
final class KeycloakRealmIT {

    @ParameterizedTest
    @ValueSource(strings = {"realm.json", "realm-produkcja.json"})
    void enforcesBruteForceLocaleAndServiceAccount(final String name) {
        final JsonNode root = KeycloakRealmIT.read(name);
        Assertions.assertEquals(
            List.of(true, 5, true, "pl", true, true),
            List.of(
                root.path("bruteForceProtected").asBoolean(),
                root.path("failureFactor").asInt(),
                root.path("internationalizationEnabled").asBoolean(),
                root.path("defaultLocale").asString(),
                KeycloakRealmIT.hasServiceClient(root),
                KeycloakRealmIT.hasServiceUser(root)
            ),
            String.format("Plik %s nie spełnia wymagań ochrony logowania, języka i konta", name)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"realm.json", "realm-produkcja.json"})
    void usesOwnLoginTheme(final String name) {
        Assertions.assertEquals(
            List.of("dostepny-kampus", true),
            List.of(
                KeycloakRealmIT.read(name).path("loginTheme").asString(),
                Path.of("..", "infra", "keycloak", "motyw", "login", "theme.properties")
                    .toFile().isFile()
            ),
            String.format("Plik %s musi używać motywu logowania z infra/keycloak/motyw", name)
        );
    }

    @Test
    void keepsProductionRealmFreeOfSampleUsers() {
        final JsonNode root = KeycloakRealmIT.read("realm-produkcja.json");
        Assertions.assertEquals(
            List.of(1, "${DK_AUTH_SERVICE_SECRET}"),
            List.of(root.path("users").size(), KeycloakRealmIT.serviceSecret(root)),
            "Realm produkcyjny musi mieć tylko konto techniczne z sekretem ze zmiennej"
        );
    }

    private static JsonNode read(final String name) {
        return JsonMapper.builder().build()
            .readTree(Path.of("..", "infra", "keycloak", name).toFile());
    }

    private static Stream<JsonNode> items(final JsonNode node) {
        return StreamSupport.stream(node.spliterator(), false);
    }

    private static String serviceSecret(final JsonNode root) {
        return KeycloakRealmIT.items(root.path("clients"))
            .filter(item -> "dostepny-kampus-serwer".equals(item.path("clientId").asString()))
            .findFirst()
            .map(item -> item.path("secret").asString())
            .orElse("");
    }

    private static boolean hasServiceClient(final JsonNode root) {
        return KeycloakRealmIT.items(root.path("clients")).anyMatch(
            item -> "dostepny-kampus-serwer".equals(item.path("clientId").asString())
                && item.path("serviceAccountsEnabled").asBoolean()
        );
    }

    private static boolean hasServiceUser(final JsonNode root) {
        return KeycloakRealmIT.items(root.path("users")).anyMatch(
            item -> "service-account-dostepny-kampus-serwer"
                .equals(item.path("username").asString())
                && KeycloakRealmIT.items(item.path("clientRoles").path("realm-management"))
                    .anyMatch(role -> "manage-users".equals(role.asString()))
        );
    }
}
