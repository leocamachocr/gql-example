CREATE TABLE answer_options (
    id          UUID    PRIMARY KEY,
    content     TEXT    NOT NULL,
    is_correct  BOOLEAN NOT NULL DEFAULT FALSE,
    question_id UUID    NOT NULL REFERENCES questions(id)
);

CREATE INDEX idx_answer_options_question_id ON answer_options(question_id);
