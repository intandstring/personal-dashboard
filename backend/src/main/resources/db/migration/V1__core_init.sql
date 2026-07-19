CREATE TABLE dashboard_layout (
    id         BIGSERIAL PRIMARY KEY,
    widget_key VARCHAR(64) NOT NULL UNIQUE,
    x          INT         NOT NULL,
    y          INT         NOT NULL,
    w          INT         NOT NULL,
    h          INT         NOT NULL,
    enabled    BOOLEAN     NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
