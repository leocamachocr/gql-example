CREATE TABLE topics (
    id          UUID         PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    description TEXT,
    course_id   UUID         NOT NULL REFERENCES courses(id)
);

CREATE INDEX idx_topics_course_id ON topics(course_id);
