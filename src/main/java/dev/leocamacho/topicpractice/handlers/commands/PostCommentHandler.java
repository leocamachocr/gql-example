package dev.leocamacho.topicpractice.handlers.commands;

import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.models.CommentTargetType;

import java.util.UUID;

public interface PostCommentHandler {

    record Command(
            CommentTargetType targetType,
            UUID targetId,
            UUID parentCommentId,
            UUID authorId,
            String authorDisplayName,
            String content
    ) {}

    sealed interface Result {
        record Success(CommentEntity comment) implements Result {}
        record ParentCommentNotFound() implements Result {}
        record AuthorNotFound() implements Result {}
        record ContentInvalid() implements Result {}
    }

    Result handle(Command command);
}
