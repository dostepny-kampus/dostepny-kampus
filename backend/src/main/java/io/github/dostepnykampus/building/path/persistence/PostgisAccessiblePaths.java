/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.building.path.persistence;

import io.github.dostepnykampus.building.path.AccessiblePath;
import io.github.dostepnykampus.building.path.AccessiblePaths;
import io.github.dostepnykampus.building.path.AccessibleRamps;
import io.github.dostepnykampus.building.path.PathStore;
import io.github.dostepnykampus.building.path.Ramp;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Import ścieżek i pochylni PWr oraz odczyt odcinków wraz z łącznikami i pochylni.
 *
 * <p>Wymagania: US1.4, BR-G6, NFR-40</p>
 *
 * @since 0.1.0
 */
@Component
public final class PostgisAccessiblePaths implements AccessiblePaths, AccessibleRamps, PathStore {

    /**
     * Dostęp do tabel accessible_paths i accessible_ramps.
     */
    private final JdbcClient jdbc;

    /**
     * Transakcja zastąpienia odcinków i pochylni.
     */
    private final TransactionOperations transaction;

    /**
     * Tworzy odczyt i zapis odcinków na bazie serwera.
     *
     * @param jdbc Dostęp do tabel accessible_paths i accessible_ramps
     * @param transaction Transakcja zastąpienia odcinków i pochylni
     */
    public PostgisAccessiblePaths(final JdbcClient jdbc, final TransactionOperations transaction) {
        this.jdbc = jdbc;
        this.transaction = transaction;
    }

    @Override
    public List<AccessiblePath> all() {
        return this.jdbc.sql(
            """
            SELECT path.id, ST_AsGeoJSON(path.line) AS line, source.remarks
            FROM accessible_path_lines AS path
            LEFT JOIN accessible_paths AS source ON source.id = path.id
            ORDER BY path.id
            """
        ).query(
            (rows, num) -> new AccessiblePath(
                rows.getString("id"), rows.getString("line"), rows.getString("remarks")
            )
        ).list();
    }

    @Override
    public List<Ramp> ramps() {
        return this.jdbc.sql(
            "SELECT id, ST_AsGeoJSON(point) AS point FROM accessible_ramps ORDER BY id"
        ).query((rows, num) -> new Ramp(rows.getString("id"), rows.getString("point"))).list();
    }

    @Override
    public void replace(final List<AccessiblePath> paths, final List<Ramp> ramps) {
        this.transaction.executeWithoutResult(
            status -> {
                this.jdbc.sql("DELETE FROM accessible_paths").update();
                this.jdbc.sql("DELETE FROM accessible_ramps").update();
                this.insertPaths(paths);
                this.insertRamps(ramps);
            }
        );
    }

    private void insertPaths(final List<AccessiblePath> paths) {
        this.jdbc.sql(
            """
            INSERT INTO accessible_paths (id, line, remarks)
            SELECT path.id, ST_SetSRID(ST_GeomFromGeoJSON(path.line), 4326), path.remarks
            FROM unnest(
                CAST(:ids AS TEXT[]), CAST(:lines AS TEXT[]), CAST(:remarks AS TEXT[])
            ) AS path (id, line, remarks)
            """
        ).param("ids", paths.stream().map(AccessiblePath::id).toArray(String[]::new))
            .param("lines", paths.stream().map(AccessiblePath::line).toArray(String[]::new))
            .param("remarks", paths.stream().map(AccessiblePath::remarks).toArray(String[]::new))
            .update();
    }

    private void insertRamps(final List<Ramp> ramps) {
        this.jdbc.sql(
            """
            INSERT INTO accessible_ramps (id, point)
            SELECT ramp.id, ST_SetSRID(ST_GeomFromGeoJSON(ramp.point), 4326)
            FROM unnest(CAST(:ids AS TEXT[]), CAST(:points AS TEXT[])) AS ramp (id, point)
            """
        ).param("ids", ramps.stream().map(Ramp::id).toArray(String[]::new))
            .param("points", ramps.stream().map(Ramp::point).toArray(String[]::new))
            .update();
    }
}
