package dev.leocamacho.topicpractice.handlers.queries;

import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;

import java.util.List;
import java.util.UUID;

public interface GetRepliesQuery {

    record Command(UUID parentCommentId) {}

    sealed interface Result {
        record Success(List<CommentEntity> replies) implements Result {}
        record CommentNotFound() implements Result {}
    }

    Result query(Command command);
}
