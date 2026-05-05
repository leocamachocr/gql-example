package dev.leocamacho.topicpractice.graphql.types;

import dev.leocamacho.topicpractice.models.CommentTargetType;

import java.util.UUID;

public record PostCommentInput(
        CommentTargetType targetType,
        UUID targetId,
        UUID parentCommentId,
        UUID authorId,
        String authorDisplayName,
        String content
) {}
