-- Dostępny Kampus
-- Author: Vladyslav Yevkov
-- Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko

CREATE FUNCTION entrance_current(source VARCHAR, own ANYELEMENT, pwr ANYELEMENT)
RETURNS ANYELEMENT LANGUAGE SQL IMMUTABLE
AS $$ SELECT CASE WHEN source = 'WALKTHROUGH' THEN own ELSE COALESCE(pwr, own) END $$;

COMMENT ON FUNCTION entrance_current(VARCHAR, ANYELEMENT, ANYELEMENT) IS
    'Bieżąca wartość oznaczenia wejścia albo jego daty: z obchodu, potem z planów PWr, potem własna (BR-24)';

CREATE OR REPLACE VIEW accessible_path_lines AS
WITH endpoints AS MATERIALIZED (
    SELECT path.id, endpoint.number, endpoint.point
    FROM accessible_paths AS path
    CROSS JOIN LATERAL (VALUES (1, ST_StartPoint(path.line)), (2, ST_EndPoint(path.line)))
        AS endpoint (number, point)
    WHERE NOT ST_IsClosed(path.line)
), open_ends AS MATERIALIZED (
    SELECT endpoint.*
    FROM endpoints AS endpoint
    WHERE NOT EXISTS (
        SELECT 1 FROM accessible_paths AS path
        WHERE path.id <> endpoint.id
            AND ST_DWithin(endpoint.point::geography, path.line::geography, 0.001)
    )
), gaps AS (
    SELECT left_end.id AS left_id, left_end.number AS left_number,
        right_end.id AS right_id, right_end.number AS right_number,
        ST_MakeLine(left_end.point, right_end.point) AS line,
        count(*) OVER (PARTITION BY left_end.id, left_end.number) AS choices
    FROM open_ends AS left_end
    JOIN open_ends AS right_end ON left_end.id <> right_end.id
        AND ST_DWithin(left_end.point::geography, right_end.point::geography, 0.25)
), paired AS (
    SELECT gap.left_id, gap.left_number, gap.right_id, gap.right_number, gap.line
    FROM gaps AS gap
    JOIN gaps AS opposite ON (opposite.left_id, opposite.left_number,
        opposite.right_id, opposite.right_number) =
        (gap.right_id, gap.right_number, gap.left_id, gap.left_number)
    WHERE gap.choices = 1 AND opposite.choices = 1
), approaches AS (
    SELECT endpoint.id, endpoint.number, entrance.building_symbol, entrance.id AS door,
        ST_MakeLine(endpoint.point, entrance.location) AS line,
        entrance_current(entrance.marking_source, entrance.marking, entrance.pwr_marking)
            AS marking,
        count(*) OVER (PARTITION BY endpoint.id, endpoint.number) AS doors,
        count(*) OVER (PARTITION BY entrance.building_symbol, entrance.id) AS ends
    FROM open_ends AS endpoint
    JOIN entrances AS entrance ON ST_DWithin(
        endpoint.point::geography, entrance.location::geography, 2
    )
    WHERE NOT EXISTS (
        SELECT 1 FROM paired AS pair
        WHERE (pair.left_id, pair.left_number) = (endpoint.id, endpoint.number)
    ) AND NOT EXISTS (
        SELECT 1 FROM accessible_paths AS path
        WHERE ST_DWithin(entrance.location::geography, path.line::geography, 0.001)
    )
), links AS (
    SELECT concat('join:', left_id, ':', left_number, ':', right_id, ':', right_number) AS id, line
    FROM paired WHERE left_id < right_id
    UNION ALL
    SELECT concat('entrance:', id, ':', number, ':', building_symbol, ':', door), line
    FROM approaches WHERE marking = 'ACCESSIBLE' AND doors = 1 AND ends = 1
)
SELECT id, line FROM accessible_paths
UNION ALL
SELECT link.id, link.line FROM links AS link
WHERE NOT EXISTS (
    SELECT 1 FROM buildings AS building
    WHERE building.outline && link.line AND ST_Relate(building.outline, link.line, 'T********')
);
