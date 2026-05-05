CREATE TABLE comment_threads (
    id          UUID         PRIMARY KEY,
    target_type VARCHAR(20)  NOT NULL,
    target_id   UUID         NOT NULL,
    CONSTRAINT uq_comment_threads_target UNIQUE (target_type, target_id)
);
