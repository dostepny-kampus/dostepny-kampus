/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.web;

import io.github.dostepnykampus.IntegrationTest;
import io.github.dostepnykampus.SampleBuilding;
import java.nio.charset.StandardCharsets;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

/**
 * Operacja getBuildingPlan zgodna ze schematem BuildingPlan kontraktu API, z odczytem warunkowym.
 *
 * <p>Wymagania: US16.1, BR-G3, NFR-34, NFR-48</p>
 *
 * @since 0.1.0
 */
@IntegrationTest
@Transactional
final class BuildingPlanContractIT {

    @Test
    void listsFloorsWithTheirRoomsInOneReply(final WebApplicationContext context)
        throws Exception {
        BuildingPlanContractIT.insertPlan(context);
        final ObjectMapper mapper = context.getBean(ObjectMapper.class);
        MatcherAssert.assertThat(
            "Plan budynku nie składa się z pięter od najniższego z obrysem, windą i pomieszczeniem bez numeru",
            mapper.readTree(
                BuildingPlanContractIT.reply(context, "G-960", "")
                    .getContentAsString(StandardCharsets.UTF_8)
            ),
            Matchers.equalTo(
                mapper.readTree(
                    """
                    {"source":"Politechnika Wrocławska","floors":[
                    {"id":"P0","label":"Parter","order":0,"floorOutline":%1$s,"rooms":[
                    {"id":"1","number":"101","function":"Winda","category":"ELEVATOR",
                    "geometry":%1$s,"labelPoint":%2$s,"labelled":true,
                    "liftId":"P0/1","liftFloors":["P0","P1"]},
                    {"id":"2","function":"Korytarz","category":"CORRIDOR","geometry":%1$s,
                    "labelPoint":%2$s,"labelled":false}]},
                    {"id":"P1","label":"1 piętro","order":1,"floorOutline":%1$s,"rooms":[
                    {"id":"9","function":"Winda","category":"ELEVATOR","geometry":%1$s,
                    "labelPoint":%2$s,"labelled":false,"liftId":"P0/1","liftFloors":["P0","P1"]}]}]}
                    """.formatted(
                        "{\"type\":\"MultiPolygon\",\"coordinates\":[[[[0,0],[1,0],[1,1],[0,0]]]]}",
                        "{\"type\":\"Point\",\"coordinates\":[0.5,0.25]}"
                    )
                )
            )
        );
    }

    @Test
    void includesEmptyFloorInBuildingPlan(final WebApplicationContext context) throws Exception {
        BuildingPlanContractIT.insertPlan(context);
        BuildingPlanContractIT.insertEmptyFloor(context);
        final ObjectMapper mapper = context.getBean(ObjectMapper.class);
        MatcherAssert.assertThat(
            "Plan nie zawiera piętra z pustym obrysem i bez pomieszczeń",
            mapper.readTree(
                BuildingPlanContractIT.reply(context, "G-960", "")
                    .getContentAsString(StandardCharsets.UTF_8)
            ).path("floors").path(2),
            Matchers.equalTo(
                mapper.readTree(
                    """
                    {"id":"P2","label":"2 piętro","order":2,
                    "floorOutline":{"type":"MultiPolygon","coordinates":[]},"rooms":[]}
                    """
                )
            )
        );
    }

    @Test
    void answersNotModifiedUntilPlanChanges(final WebApplicationContext context)
        throws Exception {
        BuildingPlanContractIT.insertPlan(context);
        final String tag = BuildingPlanContractIT.reply(context, "G-960", "")
            .getHeader(HttpHeaders.ETAG);
        final MockHttpServletResponse same = BuildingPlanContractIT.reply(context, "G-960", tag);
        context.getBean(JdbcClient.class).sql(
            "UPDATE rooms SET function = 'Toaleta' WHERE building_symbol = 'G-960' AND id = '2'"
        ).update();
        final MockHttpServletResponse changed = BuildingPlanContractIT.reply(context, "G-960", tag);
        MatcherAssert.assertThat(
            "Bieżący ETag nie dał 304 bez treści albo zmiana planu nie dała planu z nowym ETag",
            "%d %d %b %d %b".formatted(
                same.getStatus(), same.getContentLength(),
                tag != null && tag.equals(same.getHeader(HttpHeaders.ETAG)), changed.getStatus(),
                tag != null && !tag.equals(changed.getHeader(HttpHeaders.ETAG))
            ),
            Matchers.equalTo("304 0 true 200 true")
        );
    }

    @Test
    void listsNoFloorsOfBasicBuilding(final WebApplicationContext context) throws Exception {
        new SampleBuilding("G-961", "Budynek bez planu", "BASIC").wkt(
            context.getBean(JdbcClient.class), "POLYGON((0 0,0.001 0,0.001 0.001,0 0.001,0 0))"
        );
        final ObjectMapper mapper = context.getBean(ObjectMapper.class);
        MatcherAssert.assertThat(
            "Budynek podstawowy nie ma pustej listy pięter ze źródłem",
            mapper.readTree(
                BuildingPlanContractIT.reply(context, "G-961", "")
                    .getContentAsString(StandardCharsets.UTF_8)
            ),
            Matchers.equalTo(
                mapper.readTree("{\"source\":\"Politechnika Wrocławska\",\"floors\":[]}")
            )
        );
    }

    @Test
    void returnsNotFoundForUnknownBuilding(final WebApplicationContext context) throws Exception {
        final MockHttpServletResponse reply = BuildingPlanContractIT.reply(context, "G-999", "");
        MatcherAssert.assertThat(
            "Nieznany budynek nie daje 404 application/problem+json z symbolem w detail",
            String.format(
                "%d %s %s", reply.getStatus(), reply.getContentType(),
                context.getBean(ObjectMapper.class)
                    .readTree(reply.getContentAsString(StandardCharsets.UTF_8))
                    .path("detail").asString("")
            ),
            Matchers.allOf(
                Matchers.startsWith("404 application/problem+json"),
                Matchers.containsString("G-999")
            )
        );
    }

    static void insertEmptyFloor(final WebApplicationContext context) {
        context.getBean(JdbcClient.class).sql(
            """
            INSERT INTO floors (building_symbol, id, label, sort_order)
            VALUES ('G-960', 'P2', '2 piętro', 2)
            """
        ).update();
    }

    static void insertPlan(final WebApplicationContext context) {
        final JdbcClient jdbc = context.getBean(JdbcClient.class);
        new SampleBuilding("G-960", "Budynek z planem", "DETAILED")
            .wkt(jdbc, "POLYGON((0 0,0.001 0,0.001 0.001,0 0.001,0 0))");
        jdbc.sql(
            """
            INSERT INTO floors (building_symbol, id, label, sort_order, outline) VALUES
                ('G-960', 'P0', 'Parter', 0, 'SRID=4326;MULTIPOLYGON(((0 0,1 0,1 1,0 0)))'),
                ('G-960', 'P1', '1 piętro', 1, 'SRID=4326;MULTIPOLYGON(((0 0,1 0,1 1,0 0)))');
            INSERT INTO rooms (
                building_symbol, floor_id, id, number, function, category, outline,
                label_point, labelled, lift_id
            ) VALUES
                ('G-960', 'P1', '9', NULL, 'Winda', 'ELEVATOR',
                    'SRID=4326;MULTIPOLYGON(((0 0,1 0,1 1,0 0)))', 'SRID=4326;POINT(0.5 0.25)',
                    FALSE, 'P0/1'),
                ('G-960', 'P0', '1', '101', 'Winda', 'ELEVATOR',
                    'SRID=4326;MULTIPOLYGON(((0 0,1 0,1 1,0 0)))', 'SRID=4326;POINT(0.5 0.25)',
                    TRUE, 'P0/1'),
                ('G-960', 'P0', '2', NULL, 'Korytarz', 'CORRIDOR',
                    'SRID=4326;MULTIPOLYGON(((0 0,1 0,1 1,0 0)))', 'SRID=4326;POINT(0.5 0.25)',
                    FALSE, NULL)
            """
        ).update();
    }

    private static MockHttpServletResponse reply(
        final WebApplicationContext context, final String symbol, final String tag
    ) throws Exception {
        final MockHttpServletRequestBuilder request =
            MockMvcRequestBuilders.get("/buildings/{symbol}/plan", symbol);
        if (!tag.isEmpty()) {
            request.header(HttpHeaders.IF_NONE_MATCH, tag);
        }
        return context.getBean(MockMvc.class).perform(request).andReturn().getResponse();
    }
}
