-- Dostępny Kampus
-- Author: Vladyslav Yevkov
-- Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko

CREATE INDEX buildings_geography_gist ON buildings USING GIST ((outline::geography));

COMMENT ON INDEX buildings_geography_gist IS
    'Szukanie budynku w promieniu metrów od punktu, np. sąsiada wejścia w opisie położenia (BR-27)';
