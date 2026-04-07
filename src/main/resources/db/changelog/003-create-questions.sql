CREATE TABLE questions (
    id       UUID         PRIMARY KEY,
    content  TEXT         NOT NULL,
    type     VARCHAR(50)  NOT NULL,
    topic_id UUID         NOT NULL REFERENCES topics(id)
);

CREATE INDEX idx_questions_topic_id ON questions(topic_id);
