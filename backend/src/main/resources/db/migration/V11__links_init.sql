-- Links: named bookmarks with an optional description and freeform tags.
CREATE TABLE link (
    id          BIGSERIAL     PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL,
    url         VARCHAR(2048) NOT NULL,
    description VARCHAR(300),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- Tags are freeform and shared across links; color is a --palette-* slot name,
-- auto-assigned when the tag is first created.
CREATE TABLE tag (
    id         BIGSERIAL   PRIMARY KEY,
    name       VARCHAR(50) NOT NULL,
    color      VARCHAR(16) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- Tag identity is case-insensitive: "Design" and "design" are the same tag.
CREATE UNIQUE INDEX idx_tag_name_lower ON tag (lower(name));

CREATE TABLE link_tag (
    link_id BIGINT NOT NULL REFERENCES link (id) ON DELETE CASCADE,
    tag_id  BIGINT NOT NULL REFERENCES tag  (id) ON DELETE CASCADE,
    PRIMARY KEY (link_id, tag_id)
);
CREATE INDEX idx_link_tag_tag ON link_tag (tag_id);
