/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.identity.account.storage;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.dostepnykampus.identity.account.Grant;
import io.github.dostepnykampus.identity.account.StaffRole;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Testy wysyłki linku ustawienia hasła dla nowego konta w {@link KeycloakAccounts}.
 *
 * @since 0.1.0
 */
final class KeycloakAccountsTest {

    @Test
    void sendsPasswordEmailOnlyWhenEnabled() throws IOException {
        final AtomicReference<String> sent = new AtomicReference<>("");
        final AtomicReference<String> skipped = new AtomicReference<>("");
        Assertions.assertEquals(
            List.of(Grant.CREATED, "[\"UPDATE_PASSWORD\"]", Grant.CREATED, ""),
            List.of(
                KeycloakAccountsTest.invite(true, sent), sent.get(),
                KeycloakAccountsTest.invite(false, skipped), skipped.get()
            ),
            "Wysyłka linku ustawienia hasła powinna działać tylko przy dk.accounts.send-email=true"
        );
    }

    private static Grant invite(
        final boolean send, final AtomicReference<String> mail
    ) throws IOException {
        final AtomicBoolean created = new AtomicBoolean(false);
        final HttpServer srv = HttpServer.create(
            new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0
        );
        srv.createContext(
            "/token",
            exchange -> KeycloakAccountsTest.reply(exchange, "{\"access_token\":\"t\"}")
        );
        srv.createContext(
            "/admin/users",
            exchange -> KeycloakAccountsTest.handleUsers(exchange, created, mail)
        );
        srv.createContext(
            "/admin/roles/COLLECTOR",
            exchange -> KeycloakAccountsTest.reply(
                exchange, "{\"id\":\"r1\",\"name\":\"COLLECTOR\"}"
            )
        );
        srv.start();
        try {
            final String base = String.format("http://127.0.0.1:%d", srv.getAddress().getPort());
            return new KeycloakAccounts(
                new AccountSettings(
                    base.concat("/admin"), base.concat("/token"), "srv", "sec", send
                )
            ).grant("nowa@pwr.edu.pl", StaffRole.COLLECTOR);
        } finally {
            srv.stop(0);
        }
    }

    private static void handleUsers(
        final HttpExchange exchange, final AtomicBoolean created,
        final AtomicReference<String> mail
    ) throws IOException {
        final String path = exchange.getRequestURI().getPath();
        final String method = exchange.getRequestMethod();
        if ("GET".equals(method)) {
            final String body;
            if (created.get()) {
                body = "[{\"id\":\"acc-1\"}]";
            } else {
                body = "[]";
            }
            KeycloakAccountsTest.reply(exchange, body);
        } else if ("POST".equals(method) && "/admin/users".equals(path)) {
            created.set(true);
            KeycloakAccountsTest.empty(exchange, 201);
        } else if ("PUT".equals(method) && path.endsWith("/execute-actions-email")) {
            mail.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            KeycloakAccountsTest.empty(exchange, 204);
        } else {
            KeycloakAccountsTest.empty(exchange, 204);
        }
    }

    private static void reply(final HttpExchange exchange, final String json) throws IOException {
        final byte[] out = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, out.length);
        exchange.getResponseBody().write(out);
        exchange.close();
    }

    private static void empty(final HttpExchange exchange, final int status) throws IOException {
        exchange.sendResponseHeaders(status, -1);
        exchange.close();
    }
}
