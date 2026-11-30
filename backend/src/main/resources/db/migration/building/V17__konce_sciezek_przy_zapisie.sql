-- Dostępny Kampus
-- Author: Vladyslav Yevkov
-- Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko

CREATE FUNCTION crosses_building(line GEOMETRY)
RETURNS BOOLEAN LANGUAGE SQL STABLE
AS $$
    SELECT EXISTS (
        SELECT 1 FROM buildings AS building
        WHERE building.outline && line AND ST_Relate(building.outline, line, 'T********')
    )
$$;

COMMENT ON FUNCTION crosses_building(GEOMETRY) IS 'Czy linia przechodzi przez wnętrze konturu budynku';

CREATE TABLE accessible_path_open_ends (
    id TEXT NOT NULL,
    number SMALLINT NOT NULL,
    point GEOMETRY(Point, 4326) NOT NULL,
    PRIMARY KEY (id, number)
);

COMMENT ON TABLE accessible_path_open_ends IS
    'Końce odcinków PWr, których nie dotyka inny odcinek; wylicza je wyzwalacz (BR-G6)';

CREATE TABLE accessible_path_joins (
    left_id TEXT NOT NULL,
    left_number SMALLINT NOT NULL,
    right_id TEXT NOT NULL,
    right_number SMALLINT NOT NULL,
    line GEOMETRY(LineString, 4326) NOT NULL,
    PRIMARY KEY (left_id, left_number)
);

COMMENT ON TABLE accessible_path_joins IS
    'Jednoznaczne przerwy między końcami odcinków, w obu kierunkach; wylicza je wyzwalacz (BR-G6)';

CREATE PROCEDURE rebuild_accessible_path_ends()
LANGUAGE SQL
SET jit = off
AS $$
    DELETE FROM accessible_path_joins;
    DELETE FROM accessible_path_open_ends;
    INSERT INTO accessible_path_open_ends (id, number, point)
    SELECT path.id, endpoint.number, endpoint.point
    FROM accessible_paths AS path
    CROSS JOIN LATERAL (VALUES (1, ST_StartPoint(path.line)), (2, ST_EndPoint(path.line)))
        AS endpoint (number, point)
    WHERE NOT ST_IsClosed(path.line) AND NOT EXISTS (
        SELECT 1 FROM accessible_paths AS other
        WHERE other.id <> path.id
            AND ST_DWithin(endpoint.point::geography, other.line::geography, 0.001)
    );
    INSERT INTO accessible_path_joins (left_id, left_number, right_id, right_number, line)
    WITH gaps AS (
        SELECT left_end.id AS left_id, left_end.number AS left_number,
            right_end.id AS right_id, right_end.number AS right_number,
            ST_MakeLine(left_end.point, right_end.point) AS line,
            count(*) OVER (PARTITION BY left_end.id, left_end.number) AS choices
        FROM accessible_path_open_ends AS left_end
        JOIN accessible_path_open_ends AS right_end ON left_end.id <> right_end.id
            AND ST_DWithin(left_end.point::geography, right_end.point::geography, 0.25)
    )
    SELECT gap.left_id, gap.left_number, gap.right_id, gap.right_number, gap.line
    FROM gaps AS gap
    JOIN gaps AS opposite ON (opposite.left_id, opposite.left_number,
        opposite.right_id, opposite.right_number) =
        (gap.right_id, gap.right_number, gap.left_id, gap.left_number)
    WHERE gap.choices = 1 AND opposite.choices = 1;
$$;

COMMENT ON PROCEDURE rebuild_accessible_path_ends() IS
    'Wylicza od nowa końce odcinków bez styku i przerwy między nimi z accessible_paths';

CREATE FUNCTION accessible_paths_changed()
RETURNS TRIGGER LANGUAGE plpgsql
AS $$
BEGIN
    CALL rebuild_accessible_path_ends();
    RETURN NULL;
END
$$;

COMMENT ON FUNCTION accessible_paths_changed() IS
    'Po każdej zmianie odcinków wylicza od nowa ich końce i przerwy';

CREATE TRIGGER accessible_paths_ends
AFTER INSERT OR UPDATE OR DELETE OR TRUNCATE ON accessible_paths
FOR EACH STATEMENT EXECUTE FUNCTION accessible_paths_changed();

CALL rebuild_accessible_path_ends();

CREATE VIEW accessible_path_approaches AS
WITH approaches AS (
    SELECT endpoint.id AS path_id, endpoint.number AS path_end,
        entrance.building_symbol AS entrance_building, entrance.id AS entrance_id,
        ST_MakeLine(endpoint.point, entrance.location) AS line,
        entrance_current(entrance.marking_source, entrance.marking, entrance.pwr_marking)
            AS marking,
        count(*) OVER (PARTITION BY endpoint.id, endpoint.number) AS doors,
        count(*) OVER (PARTITION BY entrance.building_symbol, entrance.id) AS ends
    FROM accessible_path_open_ends AS endpoint
    JOIN entrances AS entrance ON ST_DWithin(
        endpoint.point::geography, entrance.location::geography, 2
    )
    WHERE NOT EXISTS (
        SELECT 1 FROM accessible_path_joins AS pair
        WHERE (pair.left_id, pair.left_number) = (endpoint.id, endpoint.number)
    ) AND NOT EXISTS (
        SELECT 1 FROM accessible_paths AS path
        WHERE ST_DWithin(entrance.location::geography, path.line::geography, 0.001)
    )
)
SELECT path_id, path_end, entrance_building, entrance_id, line
FROM approaches
WHERE marking = 'ACCESSIBLE' AND doors = 1 AND ends = 1 AND NOT crosses_building(line);

COMMENT ON VIEW accessible_path_approaches IS
    'Jednoznaczne dojścia od końca odcinka do wejścia dostępnego, bez przecięcia budynku (BR-G6)';

CREATE OR REPLACE VIEW accessible_path_lines AS
SELECT id, line FROM accessible_paths
UNION ALL
SELECT concat('join:', left_id, ':', left_number, ':', right_id, ':', right_number), line
FROM accessible_path_joins
WHERE left_id < right_id AND NOT crosses_building(line)
UNION ALL
SELECT concat('entrance:', path_id, ':', path_end, ':', entrance_building, ':', entrance_id),
    line
FROM accessible_path_approaches;
