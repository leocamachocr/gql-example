CREATE TABLE user_answers (
    id                 UUID      PRIMARY KEY,
    user_id            UUID      NOT NULL REFERENCES users(id),
    question_id        UUID      NOT NULL REFERENCES questions(id),
    selected_option_id UUID      NOT NULL REFERENCES answer_options(id),
    is_correct         BOOLEAN   NOT NULL,
    answered_at        TIMESTAMP NOT NULL
);

CREATE INDEX idx_user_answers_user_id     ON user_answers(user_id);
CREATE INDEX idx_user_answers_question_id ON user_answers(question_id);
