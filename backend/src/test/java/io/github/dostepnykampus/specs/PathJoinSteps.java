/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.specs;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Kroki scenariuszy łączników ścieżek dostosowanych.
 *
 * <p>Odcinki, budynek i wejście kroki zapisują w bazie w układzie PUWG 1992 daleko od
 * budynków PWr, z identyfikatorami z przedrostkiem {@code spec-}, i usuwają je po scenariuszu.
 * Oznaczenie z obchodu krok ustawia w bazie, bo obchód ma osobne scenariusze.</p>
 *
 * <p>Wymagania: US1.4, BR-G6, BR-24</p>
 *
 * @since 0.1.0
 */
public final class PathJoinSteps {

    /**
     * Przedrostek identyfikatorów danych scenariusza.
     */
    private static final String PREFIX = "spec-";

    /**
     * Budynek scenariusza dojścia.
     */
    private static final String BUILDING = "T-SPEC";

    /**
     * Wschodnia współrzędna początku odcinków w PUWG 1992.
     */
    private static final double EAST = 700_000.0;

    /**
     * Północna współrzędna pierwszego rzędu odcinków w PUWG 1992.
     */
    private static final double NORTH = 600_000.0;

    /**
     * Klient żądań HTTP do aplikacji.
     */
    private final MockMvc http;

    /**
     * Baza aplikacji.
     */
    private final JdbcClient jdbc;

    /**
     * Wiązanie JSON odpowiedzi.
     */
    private final JsonMapper mapper;

    /**
     * Identyfikatory odcinków i łączników z ostatniego pobrania.
     */
    private final List<String> fetched;

    /**
     * Numer rzędu, w którym leżą następne odcinki scenariusza.
     */
    private int row;

    /**
     * Kroki na kontekście aplikacji.
     *
     * @param http Klient żądań HTTP do aplikacji
     * @param jdbc Baza aplikacji
     * @param mapper Wiązanie JSON odpowiedzi
     */
    public PathJoinSteps(final MockMvc http, final JdbcClient jdbc, final JsonMapper mapper) {
        this.http = http;
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.fetched = new ArrayList<>(0);
        this.row = 0;
    }

    /**
     * Dwa odcinki w jednym rzędzie: koniec pierwszego i początek drugiego dzieli przerwa.
     *
     * @param first Numer odcinka, którego koniec leży przy przerwie
     * @param gap Przerwa w zapisie scenariusza, np. „6 mm” albo „2,58 m”
     * @param second Numer odcinka, którego początek leży przy przerwie
     */
    @Given("^koniec ścieżki (\\d+) leży (\\d+(?:,\\d+)? m?m) od końca ścieżki (\\d+)$")
    public void gapBetween(final String first, final String gap, final String second) {
        final double north = this.nextRow();
        this.path(first, PathJoinSteps.EAST, north, PathJoinSteps.EAST + 10.0, north);
        final double start = PathJoinSteps.EAST + 10.0 + PathJoinSteps.meters(gap);
        this.path(second, start, north, start + 10.0, north);
    }

    /**
     * Odcinek, którego koniec ma w tej samej odległości początki dwóch innych odcinków.
     *
     * @param number Numer odcinka z rozwidleniem
     * @param gap Odległość w zapisie scenariusza, np. „77 mm”
     */
    @Given(
        "^koniec ścieżki (\\d+) ma w odległości (\\d+(?:,\\d+)? m?m) "
            + "końce dwóch innych ścieżek$"
    )
    public void fork(final String number, final String gap) {
        final double north = this.nextRow();
        final double start = PathJoinSteps.EAST + 10.0 + PathJoinSteps.meters(gap);
        this.path(number, PathJoinSteps.EAST, north, PathJoinSteps.EAST + 10.0, north);
        this.path(number + "-a", start, north, start + 10.0, north);
        this.path(number + "-b", start, north, start + 10.0, north + 2.0);
    }

    /**
     * Odcinek kończy się 1 m przed jedynym wejściem budynku, oznaczonym w planach PWr jako
     * dostępne; dojście do wejścia jest na liście ścieżek.
     *
     * @throws Exception Błąd wywołania MockMvc
     */
    @Given(
        "^koniec ścieżki leży 1 m od jedynego wejścia budynku "
            + "z oznaczeniem „dostępne” z planów PWr$"
    )
    public void accessibleDoor() throws Exception {
        final double north = this.nextRow();
        final double east = PathJoinSteps.EAST;
        this.path("door", east, north, east + 10.0, north);
        this.jdbc.sql(
            """
            INSERT INTO buildings (symbol, name, outline, source) VALUES (
                :symbol, 'Budynek scenariusza', ST_Transform(
                    ST_Multi(ST_MakeEnvelope(:west, :south, :east, :north, 2180)), 4326
                ), 'test'
            )
            """
        ).param("symbol", PathJoinSteps.BUILDING).param("west", east + 11.0)
            .param("south", north).param("east", east + 21.0).param("north", north + 10.0)
            .update();
        this.jdbc.sql(
            """
            INSERT INTO entrances (id, building_symbol, main, location, marking, marking_date,
                marking_source, pwr_marking)
            VALUES (
                'drzwi', :symbol, TRUE,
                ST_Transform(ST_SetSRID(ST_MakePoint(:east, :north), 2180), 4326),
                'NO_DATA', CURRENT_DATE, 'IMPORT', 'ACCESSIBLE'
            )
            """
        ).param("symbol", PathJoinSteps.BUILDING).param("east", east + 11.0)
            .param("north", north).update();
        this.fetch();
        MatcherAssert.assertThat(
            "Wejście dostępne 1 m od końca ścieżki nie dostało dojścia",
            this.fetched,
            Matchers.hasItem(Matchers.startsWith("entrance:spec-door:"))
        );
    }

    /**
     * Gość pobiera listę ścieżek dostosowanych bez logowania.
     *
     * @throws Exception Błąd wywołania MockMvc
     */
    @When("^Gość pobierze ścieżki dostosowane$")
    public void fetch() throws Exception {
        final MockHttpServletResponse response = this.http.perform(
            MockMvcRequestBuilders.get("/accessible-paths")
        ).andReturn().getResponse();
        MatcherAssert.assertThat(
            "Lista ścieżek nie dała 200", response.getStatus(), Matchers.equalTo(200)
        );
        final JsonNode paths = this.mapper.readTree(
            response.getContentAsString(StandardCharsets.UTF_8)
        ).path("paths");
        this.fetched.clear();
        for (int index = 0; index < paths.size(); index += 1) {
            this.fetched.add(paths.path(index).path("id").asString());
        }
    }

    /**
     * Zbierający po obchodzie oznacza wejście scenariusza jako niedostępne.
     */
    @When("^Zbierający po obchodzie oznaczy to wejście jako „niedostępne”$")
    public void markInaccessible() {
        this.jdbc.sql(
            """
            UPDATE entrances SET marking = 'INACCESSIBLE', marking_source = 'WALKTHROUGH'
            WHERE building_symbol = :symbol
            """
        ).param("symbol", PathJoinSteps.BUILDING).update();
    }

    /**
     * Wśród łączników odcinków scenariusza jest tylko łącznik podanej pary.
     *
     * @param first Numer odcinka, którego koniec łączy łącznik
     * @param second Numer odcinka, którego początek łączy łącznik
     */
    @Then("^widzi łącznik tylko między ścieżkami (\\d+) i (\\d+)$")
    public void onlyJoin(final String first, final String second) {
        MatcherAssert.assertThat(
            "Serwer połączył inną przerwę niż jednoznaczną",
            this.fetched.stream().filter(id -> id.startsWith("join:spec-")).toList(),
            Matchers.contains(
                String.format("join:spec-%s:2:spec-%s:1", first, second)
            )
        );
    }

    /**
     * Po zmianie oznaczenia lista ścieżek nie ma dojścia do wejścia scenariusza.
     *
     * @throws Exception Błąd wywołania MockMvc
     */
    @Then("^ścieżki dostosowane nie mają już dojścia do tego wejścia$")
    public void noApproach() throws Exception {
        this.fetch();
        MatcherAssert.assertThat(
            "Dojście zostało przy wejściu oznaczonym jako niedostępne",
            this.fetched,
            Matchers.not(Matchers.hasItem(Matchers.startsWith("entrance:spec-door:")))
        );
    }

    /**
     * Usuwa odcinki, wejście i budynek scenariusza.
     */
    @After
    public void removeData() {
        this.jdbc.sql("DELETE FROM accessible_paths WHERE id LIKE 'spec-%'").update();
        this.jdbc.sql("DELETE FROM entrances WHERE building_symbol = :symbol")
            .param("symbol", PathJoinSteps.BUILDING).update();
        this.jdbc.sql("DELETE FROM buildings WHERE symbol = :symbol")
            .param("symbol", PathJoinSteps.BUILDING).update();
    }

    private double nextRow() {
        this.row += 1;
        return PathJoinSteps.NORTH + this.row * 100.0;
    }

    private void path(
        final String number, final double west, final double south, final double east,
        final double north
    ) {
        this.jdbc.sql(
            """
            INSERT INTO accessible_paths (id, line) VALUES (
                :id, ST_Transform(ST_SetSRID(
                    ST_MakeLine(ST_MakePoint(:west, :south), ST_MakePoint(:east, :north)), 2180
                ), 4326)
            )
            """
        ).param("id", PathJoinSteps.PREFIX + number).param("west", west)
            .param("south", south).param("east", east).param("north", north).update();
    }

    private static double meters(final String gap) {
        final String[] parts = gap.split(" ");
        final double value = Double.parseDouble(parts[0].replace(',', '.'));
        double result = value;
        if ("mm".equals(parts[1])) {
            result = value / 1000.0;
        }
        return result;
    }
}
