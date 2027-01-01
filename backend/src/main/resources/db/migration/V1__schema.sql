CREATE TABLE users (
    id             UUID PRIMARY KEY,
    email          VARCHAR(254) NOT NULL UNIQUE,
    password_hash  VARCHAR(100) NOT NULL,
    email_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    first_name     VARCHAR(100) NOT NULL,
    last_name      VARCHAR(100) NOT NULL,
    birthdate      DATE         NOT NULL,
    profile_type   VARCHAR(20)  NOT NULL,
    dev_type       VARCHAR(20),
    studio_name    VARCHAR(200),
    main_project   VARCHAR(200),
    discord        VARCHAR(100),
    os             VARCHAR(100),
    cpu            VARCHAR(100),
    gpu            VARCHAR(100),
    ram            VARCHAR(100),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE projects (
    id                  UUID PRIMARY KEY,
    owner_id            UUID          NOT NULL REFERENCES users (id),
    name                VARCHAR(200)  NOT NULL,
    platform            VARCHAR(20)   NOT NULL,
    keys_available      INTEGER       NOT NULL CHECK (keys_available >= 0),
    system_requirements VARCHAR(4000) NOT NULL,
    rewards             VARCHAR(1000) NOT NULL,
    end_date            DATE          NOT NULL,
    version             VARCHAR(100)  NOT NULL,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE favorites (
    user_id    UUID NOT NULL REFERENCES users (id),
    project_id UUID NOT NULL REFERENCES projects (id),
    PRIMARY KEY (user_id, project_id)
);

CREATE TABLE applications (
    id          UUID PRIMARY KEY,
    project_id  UUID          NOT NULL REFERENCES projects (id),
    player_id   UUID          NOT NULL REFERENCES users (id),
    motivation  VARCHAR(4000) NOT NULL,
    status      VARCHAR(20)   NOT NULL,
    key_code    VARCHAR(30),
    applied_at  TIMESTAMPTZ   NOT NULL,
    approved_at TIMESTAMPTZ,
    UNIQUE (project_id, player_id)
);

CREATE TABLE reviews (
    id             UUID PRIMARY KEY,
    application_id UUID          NOT NULL UNIQUE REFERENCES applications (id),
    rating         INTEGER       NOT NULL CHECK (rating BETWEEN 1 AND 5),
    feedback       VARCHAR(4000) NOT NULL,
    bugs_report    VARCHAR(4000) NOT NULL,
    cpu            VARCHAR(100),
    gpu            VARCHAR(100),
    ram            VARCHAR(100),
    os             VARCHAR(100),
    device_model   VARCHAR(100),
    created_at     TIMESTAMPTZ   NOT NULL
);

CREATE TABLE email_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    type       VARCHAR(20) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ
);
