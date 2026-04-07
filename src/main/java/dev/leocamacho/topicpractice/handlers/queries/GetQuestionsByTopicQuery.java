package dev.leocamacho.topicpractice.handlers.queries;

import dev.leocamacho.topicpractice.jpa.entities.QuestionEntity;

import java.util.List;
import java.util.UUID;

// ARQUITECTURA: Handler de query con paginación cursor-based
public interface GetQuestionsByTopicQuery {

    // after puede ser null (primera página)
    record Params(UUID topicId, int first, String after) {}

    sealed interface Result {
        record Success(List<QuestionEntity> questions, boolean hasNextPage,
                       String endCursor) implements Result {}
        record TopicNotFound() implements Result {}
    }

    Result query(Params params);
}
