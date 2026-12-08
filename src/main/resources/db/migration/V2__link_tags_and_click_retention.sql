CREATE TABLE link_tags (
    link_id BIGINT      NOT NULL REFERENCES short_links (id) ON DELETE CASCADE,
    tag     VARCHAR(40) NOT NULL,
    PRIMARY KEY (link_id, tag)
);

CREATE INDEX idx_link_tags_tag ON link_tags (tag);

-- The retention job deletes by day across all links.
CREATE INDEX idx_click_events_day ON click_events (occurred_on);
