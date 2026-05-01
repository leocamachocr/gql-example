CREATE TABLE quizzes (
    id UUID PRIMARY KEY,
    course_id UUID NOT NULL,
    topic_id UUID NOT NULL,
    question_count INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (course_id) REFERENCES courses(id),
    FOREIGN KEY (topic_id) REFERENCES topics(id)
);

CREATE INDEX idx_quizzes_course_id ON quizzes(course_id);
CREATE INDEX idx_quizzes_topic_id ON quizzes(topic_id);
