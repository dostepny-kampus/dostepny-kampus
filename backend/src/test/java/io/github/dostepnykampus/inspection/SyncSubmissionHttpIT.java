/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection;

import io.github.dostepnykampus.IntegrationTest;
import java.util.List;
import java.util.UUID;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tworzenie, edycja i ponawianie operacji zgłoszeń w paczce.
 *
 * <p>Wymagania: BR-9, BR-10, US4.2, US9.2</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
final class SyncSubmissionHttpIT {

    /** Treść zgłoszenia z miejsca na kampusie. */
    private static final String CONTENT = """
        "kind":"QUICK","barrierGroup":"OTHER",
        "location":{"type":"Point","coordinates":[17.06209,51.10785]},
        "photoIds":["5d1c2b3a-4e5f-4a6b-8c7d-9e0f1a2b3c4d"]
        """;

    @Test
    void remembersFirstResultAfterAnotherWrite(final WebApplicationContext context)
        throws Exception {
        final UUID id = UUID.randomUUID();
        final UUID create = UUID.randomUUID();
        final UUID edit = UUID.randomUUID();
        final JsonNode batch = SyncSubmissionHttpIT.send(
            context, "COLLECTOR.sync-owner",
            SyncSubmissionHttpIT.create(create, id), SyncSubmissionHttpIT.edit(edit, id)
        );
        final JsonNode first = batch.path(0);
        final JsonNode written = batch.path(1);
        final JsonNode retries = SyncSubmissionHttpIT.send(
            context, "COLLECTOR.sync-owner",
            SyncSubmissionHttpIT.create(create, UUID.randomUUID()),
            SyncSubmissionHttpIT.edit(edit, id), SyncSubmissionHttpIT.edit(UUID.randomUUID(), id)
        );
        final JsonNode conflict = retries.path(2);
        MatcherAssert.assertThat(
            "Utworzenie, edycja, ponowienie albo konflikt mają niepoprawny wynik",
            List.of(
                first.path("outcome").asString(), first.path("submission").path("id").asString(),
                written.path("outcome").asString(), first.equals(retries.path(0)),
                written.equals(retries.path(1)), conflict.path("outcome").asString(),
                conflict.path("submission").path("version").asInt()
            ),
            Matchers.contains("APPLIED", id.toString(), "APPLIED", true, true, "CONFLICT", 2)
        );
    }

    @Test
    void rejectsForeignUpdateAndKeepsProcessing(final WebApplicationContext context)
        throws Exception {
        final UUID id = UUID.randomUUID();
        final UUID edit = UUID.randomUUID();
        SyncSubmissionHttpIT.send(
            context, "COLLECTOR.sync-owner", SyncSubmissionHttpIT.create(UUID.randomUUID(), id)
        );
        final JsonNode results = SyncSubmissionHttpIT.send(
            context, "COLLECTOR.sync-other", SyncSubmissionHttpIT.edit(edit, id),
            SyncSubmissionHttpIT.create(UUID.randomUUID(), UUID.randomUUID())
        );
        MatcherAssert.assertThat(
            "Cudza edycja przeszła, zatrzymała paczkę albo zajęła identyfikator autora",
            List.of(
                results.path(0).path("problem").path("status").asInt(),
                results.path(1).path("outcome").asString(),
                SyncSubmissionHttpIT.send(
                    context, "COLLECTOR.sync-owner", SyncSubmissionHttpIT.edit(edit, id)
                ).path(0).path("outcome").asString()
            ),
            Matchers.contains(403, "APPLIED", "APPLIED")
        );
    }

    @Test
    void rejectsUpdateWithoutCollector(final WebApplicationContext context) throws Exception {
        final JsonNode result = SyncSubmissionHttpIT.send(
            context, "VISITOR.sync-visitor",
            SyncSubmissionHttpIT.edit(UUID.randomUUID(), UUID.randomUUID())
        ).path(0);
        MatcherAssert.assertThat(
            "Edycja bez roli Zbierającego nie dostała odmowy 403",
            List.of(
                result.path("outcome").asString(), result.path("problem").path("status").asInt()
            ),
            Matchers.contains("REJECTED", 403)
        );
    }

    @Test
    void rejectsBrokenIdAndKeepsBatch(final WebApplicationContext context) throws Exception {
        final JsonNode results = SyncSubmissionHttpIT.send(
            context, "COLLECTOR.sync-owner", SyncSubmissionHttpIT.brokenEdit(),
            SyncSubmissionHttpIT.create(UUID.randomUUID(), UUID.randomUUID())
        );
        MatcherAssert.assertThat(
            "Zły identyfikator edycji nie dał odmowy 400 albo zatrzymał paczkę",
            List.of(
                results.path(0).path("outcome").asString(),
                results.path(0).path("problem").path("status").asInt(),
                results.path(1).path("outcome").asString()
            ),
            Matchers.contains("REJECTED", 400, "APPLIED")
        );
    }

    @Test
    void remembersRejectionFromService(final WebApplicationContext context) throws Exception {
        final String outside = """
            {"clientOperationId":"%s","type":"CREATE_SUBMISSION",
            "newSubmission":{"id":"%s","kind":"QUICK","barrierGroup":"OTHER",
            "location":{"type":"Point","coordinates":[17.0453,51.108]},
            "photoIds":["5d1c2b3a-4e5f-4a6b-8c7d-9e0f1a2b3c4d"]}}
            """.formatted(UUID.randomUUID(), UUID.randomUUID());
        final JsonNode first = SyncSubmissionHttpIT.send(
            context, "COLLECTOR.sync-owner", outside,
            SyncSubmissionHttpIT.create(UUID.randomUUID(), UUID.randomUUID())
        );
        MatcherAssert.assertThat(
            "Odmowa z zapisu zgłoszenia wycofała paczkę albo nie została zapamiętana",
            List.of(
                first.path(0).path("problem").path("status").asInt(),
                first.path(1).path("outcome").asString(),
                first.path(0).equals(
                    SyncSubmissionHttpIT.send(context, "COLLECTOR.sync-owner", outside).path(0)
                )
            ),
            Matchers.contains(400, "APPLIED", true)
        );
    }

    private static String create(final UUID operation, final UUID id) {
        return """
            {"clientOperationId":"%s","type":"CREATE_SUBMISSION",
            "newSubmission":{"id":"%s",%s}}
            """.formatted(operation, id, SyncSubmissionHttpIT.CONTENT);
    }

    private static String brokenEdit() {
        return """
            {"clientOperationId":"%s","type":"UPDATE_SUBMISSION","submissionId":"nie-uuid",
            "submissionUpdate":{"version":1,%s}}
            """.formatted(UUID.randomUUID(), SyncSubmissionHttpIT.CONTENT);
    }

    private static String edit(final UUID operation, final UUID id) {
        return """
            {"clientOperationId":"%s","type":"UPDATE_SUBMISSION","submissionId":"%s",
            "submissionUpdate":{"version":1,%s}}
            """.formatted(operation, id, SyncSubmissionHttpIT.CONTENT);
    }

    private static JsonNode send(
        final WebApplicationContext context, final String token, final String... operations
    ) throws Exception {
        final MockHttpServletResponse response = context.getBean(MockMvc.class).perform(
            MockMvcRequestBuilders.post("/sync/push").contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, "Bearer %s".formatted(token))
                .content("{\"operations\":[%s]}".formatted(String.join(",", operations)))
        ).andReturn().getResponse();
        MatcherAssert.assertThat(
            "Paczka powinna zwrócić wyniki operacji", response.getStatus(), Matchers.equalTo(200)
        );
        return context.getBean(JsonMapper.class).readTree(response.getContentAsString())
            .path("results");
    }
}
