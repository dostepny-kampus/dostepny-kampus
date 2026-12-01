/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.room.persistence;

import io.github.dostepnykampus.building.api.CampusGuidance;
import io.github.dostepnykampus.building.domain.FloorList;
import io.github.dostepnykampus.building.room.FloorRooms;
import io.github.dostepnykampus.building.room.RoomFacilities;
import io.github.dostepnykampus.building.room.RoomList;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Pomieszczenia piętra z tabel floors i rooms, z obrysem piętra policzonym przy imporcie.
 * Winda podaje piętra pomieszczeń z tym samym lift_id od najniższego. Odczyt wyposażenia
 * budynku obejmuje windy i toalety z planów bez geometrii.
 *
 * <p>Wymagania: US16.1, NFR-40</p>
 *
 * @since 0.1.0
 */
@Component
public final class PostgisFloorRooms implements FloorRooms, RoomFacilities {

    /**
     * Dostęp do tabel floors i rooms.
     */
    private final JdbcClient jdbc;

    /**
     * Tworzy odczyt pomieszczeń na bazie serwera.
     *
     * @param jdbc Dostęp do tabel floors i rooms
     */
    public PostgisFloorRooms(final JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<RoomList> rooms(final String building, final String floor) {
        return this.jdbc.sql(
            """
            SELECT COALESCE(
                ST_AsGeoJSON(outline), '{"type":"MultiPolygon","coordinates":[]}'
            ) FROM floors WHERE building_symbol = :building AND id = :floor
            """
        ).param("building", building).param("floor", floor).query(String.class).optional().map(
            outline -> new RoomList(
                FloorList.PWR_SOURCE, outline, this.listed(building, floor)
            )
        );
    }

    @Override
    public List<CampusGuidance.Facility> facilities(final String symbol) {
        return this.jdbc.sql(
            """
            SELECT DISTINCT f.id, f.label, f.sort_order, r.category, r.lift_id
            FROM rooms r JOIN floors f
                ON f.building_symbol = r.building_symbol AND f.id = r.floor_id
            WHERE r.building_symbol = :symbol
                AND ((r.category = 'ELEVATOR' AND r.lift_id IS NOT NULL)
                    OR r.category IN ('TOILET', 'ACCESSIBLE_TOILET'))
            ORDER BY f.sort_order, f.id, r.lift_id NULLS LAST, r.category
            """
        ).param("symbol", symbol).query((rows, num) -> PostgisFloorRooms.facility(rows)).list();
    }

    private static CampusGuidance.Facility facility(final ResultSet row) throws SQLException {
        final String floor = row.getString("id");
        final String label = row.getString("label");
        final String category = row.getString("category");
        final CampusGuidance.Facility result;
        if ("ELEVATOR".equals(category)) {
            result = new CampusGuidance.LiftStop(
                Objects.requireNonNull(row.getString("lift_id")), floor, label
            );
        } else {
            result = new CampusGuidance.ToiletFloor(
                floor, label, "ACCESSIBLE_TOILET".equals(category)
            );
        }
        return result;
    }

    private List<RoomList.Room> listed(final String building, final String floor) {
        return this.jdbc.sql(
            """
            SELECT id, number, function, category, ST_AsGeoJSON(outline) AS shape,
                ST_AsGeoJSON(label_point) AS label, labelled, lift_id,
                ARRAY(
                    SELECT lift.floor_id
                    FROM rooms lift JOIN floors level
                        ON level.building_symbol = lift.building_symbol AND level.id = lift.floor_id
                    WHERE lift.building_symbol = room.building_symbol
                        AND lift.lift_id = room.lift_id
                    GROUP BY lift.floor_id, level.sort_order
                    ORDER BY level.sort_order
                ) AS lift_floors
            FROM rooms room WHERE building_symbol = :building AND floor_id = :floor
            ORDER BY id
            """
        ).param("building", building).param("floor", floor).query(
            (rows, num) -> {
                final List<String> floors = List.of(
                    (String[]) rows.getArray("lift_floors").getArray()
                );
                return new RoomList.Room(
                    rows.getString("id"), rows.getString("number"), rows.getString("function"),
                    rows.getString("category"), rows.getString("shape"),
                    rows.getString("label"), rows.getBoolean("labelled"),
                    Optional.ofNullable(rows.getString("lift_id"))
                        .map(lift -> new RoomList.Lift(lift, floors)).orElse(null)
                );
            }
        ).list();
    }
}
