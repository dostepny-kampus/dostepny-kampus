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
import tools.jackson.databind.JsonNode;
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
        FloorRoomsContractIT.insertPlan(context);
        final ObjectMapper mapper = context.getBean(ObjectMapper.class);
        final JsonNode ground =
            BuildingPlanContractIT.json(context, "/buildings/G-960/floors/P0/rooms");
        final JsonNode upper =
            BuildingPlanContractIT.json(context, "/buildings/G-960/floors/P1/rooms");
        MatcherAssert.assertThat(
            "Plan budynku nie składa się z pięter od najniższego i pomieszczeń z listFloorRooms",
            mapper.readTree(
                BuildingPlanContractIT.reply(context, "G-960", "")
                    .getContentAsString(StandardCharsets.UTF_8)
            ),
            Matchers.equalTo(
                mapper.readTree(
                    """
                    {"source":"Politechnika Wrocławska","floors":[
                    {"id":"P0","label":"Parter","order":0,"floorOutline":%s,"rooms":%s},
                    {"id":"P1","label":"1 piętro","order":1,"floorOutline":%s,"rooms":%s}]}
                    """.formatted(
                        ground.get("floorOutline"), ground.get("rooms"),
                        upper.get("floorOutline"), upper.get("rooms")
                    )
                )
            )
        );
    }

    @Test
    void includesEmptyFloorInBuildingPlan(final WebApplicationContext context) throws Exception {
        FloorRoomsContractIT.insertPlan(context);
        FloorRoomsContractIT.insertEmptyFloor(context);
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
        FloorRoomsContractIT.insertPlan(context);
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

    private static JsonNode json(final WebApplicationContext context, final String path)
        throws Exception {
        return context.getBean(ObjectMapper.class).readTree(
            context.getBean(MockMvc.class).perform(MockMvcRequestBuilders.get(path)).andReturn()
                .getResponse().getContentAsString(StandardCharsets.UTF_8)
        );
    }
}
