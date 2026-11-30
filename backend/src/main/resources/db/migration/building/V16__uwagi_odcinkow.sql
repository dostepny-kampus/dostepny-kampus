-- Dostępny Kampus
-- Author: Vladyslav Yevkov
-- Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko

ALTER TABLE accessible_paths ADD COLUMN remarks TEXT CHECK (remarks <> '');

COMMENT ON COLUMN accessible_paths.remarks IS 'Uwaga odcinka z danych PWr; NULL bez uwagi';
