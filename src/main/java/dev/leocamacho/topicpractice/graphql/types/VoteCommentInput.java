package dev.leocamacho.topicpractice.graphql.types;

import dev.leocamacho.topicpractice.models.KarmaVoteValue;

import java.util.UUID;

public record VoteCommentInput(
        UUID commentId,
        UUID voterId,
        KarmaVoteValue value
) {}
