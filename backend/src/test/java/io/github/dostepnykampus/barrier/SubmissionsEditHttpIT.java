/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.barrier;

import io.github.dostepnykampus.AsCollector;
import io.github.dostepnykampus.IntegrationTest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

/**
 * PUT /submissions/{id} zapisuje edycję tylko
 * z wersji, którą ma serwer; inaczej daje 409 z wersją z serwera.
 * Bez transakcji testowej, jak na produkcji; wiersze usuwane po teście.
 *
 * <p>Wymagania: US8.3, US9.3, BR-10, BR-18</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
final class SubmissionsEditHttpIT {

    /**
     * Wiersz zarezerwowany dla sekwencyjnych scenariuszy tej klasy, usuwany po każdym teście.
     */
    private static final UUID ID = UUID.fromString("c4e7b2d9-1a3f-4e8c-b6d0-5f9a2e7c1d84");

    /** Przyjęte zgłoszenie wskazywane jako pierwowzór w próbie edycji. */
    private static final UUID ORIGINAL = UUID.fromString("068af45d-2f4d-4710-a92c-6cad745c2e6a");

    @AfterEach
    void clean(final WebApplicationContext context) {
        new SampleSubmissions(context).remove(
            List.of(SubmissionsEditHttpIT.ID, SubmissionsEditHttpIT.ORIGINAL)
        );
    }

    @Test
    void savesEditAsNextVersion(final WebApplicationContext context)
        throws Exception {
        MatcherAssert.assertThat(
            "Edycja wersji 1 nie daje wersji 2",
            SubmissionsEditHttpIT.field(context, "SENT", 1, "/version"),
            Matchers.equalTo("2")
        );
    }

    @Test
    void returnsRejectedToSent(final WebApplicationContext context)
        throws Exception {
        MatcherAssert.assertThat(
            "Poprawka odrzuconego zgłoszenia nie wraca do statusu „wysłane”",
            SubmissionsEditHttpIT.field(context, "REJECTED", 1, "/status"),
            Matchers.equalTo("SENT")
        );
    }

    @Test
    void clearsRejectionOfEditedSubmission(final WebApplicationContext context)
        throws Exception {
        new SampleSubmissions(context).add(
            SubmissionsEditHttpIT.ID, "REJECTED",
            SampleSubmissions.quick(UUID.fromString("5d1c2b3a-4e5f-4a6b-8c7d-9e0f1a2b3c4d"))
        );
        context.getBean(JdbcClient.class)
            .sql("UPDATE submissions SET rejection_reason = 'Nieczytelne' WHERE id = :id")
            .param("id", SubmissionsEditHttpIT.ID).update();
        MatcherAssert.assertThat(
            "Poprawka odrzuconego zgłoszenia zostawiła stary powód odrzucenia",
            context.getBean(ObjectMapper.class).readTree(
                SubmissionsEditHttpIT.put(context, SubmissionsEditHttpIT.ID, "1")
                    .getContentAsString(StandardCharsets.UTF_8)
            ).has("rejectionReason"),
            Matchers.equalTo(false)
        );
    }

    @Test
    void givesServerVersionOnConflict(final WebApplicationContext context)
        throws Exception {
        MatcherAssert.assertThat(
            "Konflikt wersji nie zwraca wersji 2 z serwera",
            SubmissionsEditHttpIT.field(context, "SENT", 2, "/serverSubmission/version"),
            Matchers.equalTo("2")
        );
    }

    @Test
    void rejectsStaleVersion(final WebApplicationContext context) throws Exception {
        MatcherAssert.assertThat(
            "Edycja starej wersji nie daje 409",
            SubmissionsEditHttpIT.edit(context, "SENT", 2, "1").getStatus(),
            Matchers.equalTo(409)
        );
    }

    @Test
    void locksAcceptedSubmission(final WebApplicationContext context)
        throws Exception {
        MatcherAssert.assertThat(
            "Edycja zgłoszenia przyjętego nie daje 409",
            SubmissionsEditHttpIT.edit(context, "ACCEPTED", 1, "1").getStatus(),
            Matchers.equalTo(409)
        );
    }

    @Test
    void findsNoUnknownSubmission(final WebApplicationContext context)
        throws Exception {
        MatcherAssert.assertThat(
            "Edycja nieistniejącego zgłoszenia nie daje 404",
            SubmissionsEditHttpIT.put(context, SubmissionsEditHttpIT.ID, "1").getStatus(),
            Matchers.equalTo(404)
        );
    }

    @Test
    void keepsReplacedSubmissionUnchanged(final WebApplicationContext context)
        throws Exception {
        new SampleSubmissions(context).add(
            SubmissionsEditHttpIT.ORIGINAL, "ACCEPTED", SampleSubmissions.quick(UUID.randomUUID())
        );
        MatcherAssert.assertThat(
            "Edycja ustawiła pole replacesSubmissionId albo nie dała 400",
            "%d %s".formatted(
                SubmissionsEditHttpIT.edit(
                    context, "SENT", 1,
                    "1,\"replacesSubmissionId\":\"%s\"".formatted(SubmissionsEditHttpIT.ORIGINAL)
                ).getStatus(),
                context.getBean(JdbcClient.class).sql(
                    String.join(
                        "", "SELECT coalesce(content ->> 'replacesSubmissionId', 'brak')",
                        " FROM submissions WHERE id = :id"
                    )
                ).param("id", SubmissionsEditHttpIT.ID).query(String.class).single()
            ),
            Matchers.equalTo("400 brak")
        );
    }

    private static String field(
        final WebApplicationContext context, final String status, final int version,
        final String pointer
    ) throws Exception {
        return context.getBean(ObjectMapper.class).readTree(
            SubmissionsEditHttpIT.edit(context, status, version, "1")
                .getContentAsString(StandardCharsets.UTF_8)
        ).at(pointer).asString();
    }

    private static MockHttpServletResponse edit(
        final WebApplicationContext context, final String status, final int version,
        final String base
    ) throws Exception {
        final SampleSubmissions samples = new SampleSubmissions(context);
        samples.add(
            SubmissionsEditHttpIT.ID, status,
            SampleSubmissions.quick(UUID.fromString("5d1c2b3a-4e5f-4a6b-8c7d-9e0f1a2b3c4d"))
        );
        samples.version(SubmissionsEditHttpIT.ID, version);
        return SubmissionsEditHttpIT.put(context, SubmissionsEditHttpIT.ID, base);
    }

    private static MockHttpServletResponse put(
        final WebApplicationContext context, final UUID id, final String base
    ) throws Exception {
        return context.getBean(MockMvc.class).perform(
            MockMvcRequestBuilders.put("/submissions/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(SubmissionsEditHttpIT.body(base))
                .with(new AsCollector())
        ).andReturn().getResponse();
    }

    private static String body(final String base) {
        return String.join(
            "",
            "{\"version\":", base, ",\"kind\":\"QUICK\",\"barrierGroup\":\"OTHER\",",
            "\"location\":{\"type\":\"Point\",\"coordinates\":[17.0,51.0]},",
            "\"photoIds\":[\"5d1c2b3a-4e5f-4a6b-8c7d-9e0f1a2b3c4d\"]}"
        );
    }
}
