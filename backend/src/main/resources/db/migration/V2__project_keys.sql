-- The developer now supplies the keys; the number left is counted instead of stored.
CREATE TABLE project_keys (
    id             UUID PRIMARY KEY,
    project_id     UUID         NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    code           VARCHAR(200) NOT NULL,
    application_id UUID UNIQUE REFERENCES applications (id) ON DELETE SET NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (project_id, code)
);

ALTER TABLE projects DROP COLUMN keys_available;
ALTER TABLE applications ALTER COLUMN key_code TYPE VARCHAR(200);
