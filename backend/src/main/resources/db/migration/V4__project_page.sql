ALTER TABLE projects ADD COLUMN description VARCHAR(4000) NOT NULL DEFAULT '';

-- Kept in the database so that a single backup holds everything.
CREATE TABLE project_images (
    id           UUID PRIMARY KEY,
    project_id   UUID        NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    content_type VARCHAR(20) NOT NULL,
    data         BYTEA       NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL
);
CREATE INDEX project_images_project ON project_images (project_id);
