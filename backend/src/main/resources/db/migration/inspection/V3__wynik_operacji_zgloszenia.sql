-- Dostępny Kampus
-- Author: Vladyslav Yevkov
-- Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko

CREATE TABLE sync_submission_operations (
    author VARCHAR(255) NOT NULL,
    operation_id UUID NOT NULL,
    result JSONB NOT NULL DEFAULT '{}',
    PRIMARY KEY (author, operation_id)
);

COMMENT ON TABLE sync_submission_operations IS 'Pierwsze wyniki operacji zgłoszeń według konta i identyfikatora (BR-9)';
