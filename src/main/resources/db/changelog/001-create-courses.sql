CREATE TABLE courses (
    id          UUID        PRIMARY KEY,
    name        VARCHAR(255) NOT NULL UNIQUE,
    description TEXT
);
