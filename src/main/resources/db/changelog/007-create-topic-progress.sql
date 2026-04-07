CREATE TABLE topic_progress (
    id              UUID    PRIMARY KEY,
    user_id         UUID    NOT NULL REFERENCES users(id),
    topic_id        UUID    NOT NULL REFERENCES topics(id),
    correct_answers INT     NOT NULL DEFAULT 0,
    total_answers   INT     NOT NULL DEFAULT 0,
    mastery_score   INT     NOT NULL DEFAULT 0,
    CONSTRAINT uq_topic_progress_user_topic UNIQUE (user_id, topic_id)
);

CREATE INDEX idx_topic_progress_user_id      ON topic_progress(user_id);
CREATE INDEX idx_topic_progress_mastery_score ON topic_progress(user_id, mastery_score);
