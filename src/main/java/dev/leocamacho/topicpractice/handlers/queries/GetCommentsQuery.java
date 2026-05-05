package dev.leocamacho.topicpractice.handlers.queries;

import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.models.CommentTargetType;

import java.util.List;
import java.util.UUID;

public interface GetCommentsQuery {

    record Command(CommentTargetType targetType, UUID targetId) {}

    sealed interface Result {
        record Success(List<CommentEntity> comments) implements Result {}
        record ThreadNotFound() implements Result {}
    }

    Result query(Command command);
}
