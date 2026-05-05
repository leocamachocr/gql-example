CREATE TABLE comments (
    id                  UUID          PRIMARY KEY,
    content             VARCHAR(2000) NOT NULL,
    author_id           UUID          NOT NULL REFERENCES users(id),
    author_display_name VARCHAR(255)  NOT NULL,
    thread_id           UUID          NOT NULL REFERENCES comment_threads(id),
    parent_comment_id   UUID          REFERENCES comments(id),
    created_at          TIMESTAMP     NOT NULL
);

CREATE INDEX idx_comments_thread_id    ON comments(thread_id);
CREATE INDEX idx_comments_parent_id    ON comments(parent_comment_id);
