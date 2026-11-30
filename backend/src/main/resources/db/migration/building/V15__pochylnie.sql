-- Dostępny Kampus
-- Author: Vladyslav Yevkov
-- Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko

CREATE TABLE accessible_ramps (
    id TEXT PRIMARY KEY,
    point GEOMETRY(POINT, 4326) NOT NULL
);

COMMENT ON TABLE accessible_ramps IS 'Pochylnie z mapy kampusu PWr (US1.4, NFR-40)';
COMMENT ON COLUMN accessible_ramps.id IS 'Numer obiektu pochylni w warstwie PWr';
COMMENT ON COLUMN accessible_ramps.point IS 'Położenie pochylni w WGS84';
