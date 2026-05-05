CREATE TABLE karma_votes (
    id         UUID     PRIMARY KEY,
    comment_id UUID     NOT NULL REFERENCES comments(id),
    voter_id   UUID     NOT NULL REFERENCES users(id),
    value      SMALLINT NOT NULL,
    CONSTRAINT uq_karma_votes_comment_voter UNIQUE (comment_id, voter_id)
);
