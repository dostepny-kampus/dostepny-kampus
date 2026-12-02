/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.dialogue;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.dostepnykampus.IntegrationTest;
import io.github.dostepnykampus.OpenApiContract;
import io.github.dostepnykampus.SampleBuilding;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Testy integracyjne HTTP silnika dialogu ({@code POST /voice/turns},
 * {@code GET} i {@code DELETE /voice/turns/current}) na rzeczywistym PostGIS:
 * scenariusze E2E, izolacja właściciela, błędy wejścia oraz brak danych wrażliwych w logach.
 *
 * <p>Wymagania: US4.2, US4.3, US18.2, US19.1, BR-8, BR-25, NFR-42, NFR-57</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
@Transactional
final class DialogueHttpIT {

    @Test
    void findsRoomAndEntranceFromPostgisMatchingOpenApiContract(
        final WebApplicationContext context
    ) throws Exception {
        DialogueHttpIT.seedBuilding(context.getBean(JdbcClient.class));
        final MockMvc mvc = context.getBean(MockMvc.class);
        final ObjectMapper mapper = context.getBean(ObjectMapper.class);
        final JsonNode room = DialogueHttpIT.postTurn(
            mvc, mapper, "{\"text\":\"Gdzie jest sala 329 w G-99?\"}", ""
        );
        final JsonNode entrance = DialogueHttpIT.postTurn(
            mvc, mapper, "{\"text\":\"Jakim wejściem wejdę do G-99?\"}", ""
        );
        Assertions.assertEquals(
            List.of("OPEN_ROOM_CARD", "329", "OPEN_ENTRANCE", "e-991"),
            List.of(
                room.path("action").path("type").asString(),
                room.path("action").path("roomNumber").asString(),
                entrance.path("action").path("type").asString(),
                entrance.path("action").path("entranceId").asString()
            ),
            "Silnik dialogu powinien zwracać salę 329 i polecane wejście z bazy PostGIS"
        );
    }

    @Test
    void keepsAnaphoraHistoryPerOwnerAndResetsSession(
        final WebApplicationContext context
    ) throws Exception {
        DialogueHttpIT.seedBuilding(context.getBean(JdbcClient.class));
        final MockMvc mvc = context.getBean(MockMvc.class);
        final ObjectMapper mapper = context.getBean(ObjectMapper.class);
        final JsonNode follow = DialogueHttpIT.postTurn(
            mvc, mapper,
            String.format(
                "{\"sessionId\":\"%s\",\"text\":\"A czy działa tam winda?\"}",
                DialogueHttpIT.postTurn(
                    mvc, mapper, "{\"text\":\"Czy w G-99 są bariery?\"}", "Bearer VISITOR.anna"
                ).path("sessionId").asString()
            ),
            "Bearer VISITOR.anna"
        );
        final int own = DialogueHttpIT.history(mvc, mapper, "Bearer VISITOR.anna")
            .path("exchanges").size();
        final int other = DialogueHttpIT.history(mvc, mapper, "Bearer VISITOR.marek")
            .path("exchanges").size();
        mvc.perform(
            MockMvcRequestBuilders.delete("/voice/turns/current")
                .header(HttpHeaders.AUTHORIZATION, "Bearer VISITOR.anna")
        ).andExpect(new OpenApiContract());
        Assertions.assertEquals(
            List.of("FOCUS_BUILDING", "G-99", 2, 0, 0),
            List.of(
                follow.path("action").path("type").asString(),
                follow.path("action").path("buildingSymbol").asString(),
                own,
                other,
                DialogueHttpIT.history(mvc, mapper, "Bearer VISITOR.anna")
                    .path("exchanges").size()
            ),
            "Historia i anafora powinny należeć wyłącznie do właściciela i znikać po resecie"
        );
    }

    @Test
    void guardsGuestReportAppliesCalmToneToIronyAndHandlesOutOfScope(
        final WebApplicationContext context
    ) throws Exception {
        DialogueHttpIT.seedBuilding(context.getBean(JdbcClient.class));
        final MockMvc mvc = context.getBean(MockMvc.class);
        final ObjectMapper mapper = context.getBean(ObjectMapper.class);
        final JsonNode guest = DialogueHttpIT.postTurn(
            mvc, mapper, "{\"text\":\"Zgłoś zepsutą windę w G-99\"}", ""
        );
        final JsonNode signed = DialogueHttpIT.postTurn(
            mvc, mapper,
            "{\"text\":\"Świetnie, znowu winda w G-99 nie działa, zgłoś to\"}",
            "Bearer VISITOR.anna"
        );
        Assertions.assertEquals(
            List.of("SIGN_IN_REQUIRED", "REQUIRE_SIGN_IN", "CALM", true, "STAY_IN_SHEET"),
            List.of(
                guest.path("state").asString(),
                guest.path("action").path("type").asString(),
                signed.path("tone").asString(),
                !"REQUIRE_SIGN_IN".equals(signed.path("action").path("type").asString()),
                DialogueHttpIT.postTurn(
                    mvc, mapper, "{\"text\":\"Jaka będzie pogoda jutro?\"}", ""
                ).path("action").path("type").asString()
            ),
            "Gość musi się zalogować przy zgłoszeniu, ironia daje ton CALM, a spoza zakresu zostaje"
        );
    }

    @Test
    void rejectsEmptyTextOversizedAudioAndNeverLogsUtterancesOrCoordinates(
        final WebApplicationContext context
    ) throws Exception {
        final MockMvc mvc = context.getBean(MockMvc.class);
        final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        final ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        root.addAppender(logs);
        try {
            mvc.perform(
                MockMvcRequestBuilders.post("/voice/turns")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"text\":\"Sekretna wypowiedź 51.107885 17.038538\"}")
            );
            Assertions.assertEquals(
                List.of(400, 413, false),
                List.of(
                    mvc.perform(
                        MockMvcRequestBuilders.post("/voice/turns")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}")
                    ).andReturn().getResponse().getStatus(),
                    mvc.perform(
                        MockMvcRequestBuilders.multipart("/voice/turns")
                            .file(DialogueHttpIT.oversizedAudio())
                    ).andReturn().getResponse().getStatus(),
                    logs.list.stream()
                        .map(ILoggingEvent::getFormattedMessage)
                        .anyMatch(msg -> msg.contains("Sekretna") || msg.contains("51.107885"))
                ),
                "Pusty tekst ma dać 400, nagranie ponad 2 MB 413, a logi nie mogą zawierać PII"
            );
        } finally {
            root.detachAppender(logs);
        }
    }

    private static MockMultipartFile oversizedAudio() {
        return new MockMultipartFile("audio", "a.wav", "audio/wav", new byte[2_000_001]);
    }

    private static JsonNode postTurn(
        final MockMvc mvc, final ObjectMapper mapper, final String body, final String auth
    ) throws Exception {
        final MockHttpServletRequestBuilder req = MockMvcRequestBuilders.post("/voice/turns")
            .contentType(MediaType.APPLICATION_JSON)
            .content(body);
        if (!auth.isEmpty()) {
            req.header(HttpHeaders.AUTHORIZATION, auth);
        }
        return mapper.readTree(
            mvc.perform(req).andExpect(new OpenApiContract())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)
        );
    }

    private static JsonNode history(
        final MockMvc mvc, final ObjectMapper mapper, final String auth
    ) throws Exception {
        return mapper.readTree(
            mvc.perform(
                MockMvcRequestBuilders.get("/voice/turns/current")
                    .header(HttpHeaders.AUTHORIZATION, auth)
            ).andExpect(new OpenApiContract())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)
        );
    }

    private static void seedBuilding(final JdbcClient jdbc) {
        new SampleBuilding("G-99", "Budynek testu dialogu", "DETAILED").wkt(
            jdbc, "POLYGON((17 51,17.001 51,17.001 51.001,17 51.001,17 51))"
        );
        jdbc.sql(
            """
            INSERT INTO entrances (id, building_symbol, main, location, marking,
                marking_date, marking_source, name)
            VALUES ('e-991', 'G-99', TRUE, ST_SetSRID(ST_MakePoint(17, 51), 4326),
                'ACCESSIBLE', DATE '2026-11-01', 'IMPORT', 'Główne')
            """
        ).update();
        jdbc.sql(
            """
            INSERT INTO floors (building_symbol, id, label, sort_order)
            VALUES ('G-99', 'L0', 'Parter', 0), ('G-99', 'L3', '3 piętro', 3)
            """
        ).update();
        jdbc.sql(
            """
            INSERT INTO rooms (building_symbol, floor_id, id, number, function, category, outline,
                label_point, labelled, lift_id)
            SELECT 'G-99', floor, id, number, category, category, shape,
                ST_PointOnSurface(shape), TRUE, shaft
            FROM (VALUES
                ('L0', 'lift-99', NULL, 'ELEVATOR', 'shaft-99'),
                ('L3', 'room-329', '329', 'CLASSROOM', NULL)
            ) AS place (floor, id, number, category, shaft),
            LATERAL (
                SELECT 'SRID=4326;MULTIPOLYGON(((17 51,17.0005 51,17.0005 51.0005,17 51)))'
                    ::geometry AS shape
            ) AS form
            """
        ).update();
    }
}
