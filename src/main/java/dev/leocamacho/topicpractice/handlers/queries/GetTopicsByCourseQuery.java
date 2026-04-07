package dev.leocamacho.topicpractice.handlers.queries;

import dev.leocamacho.topicpractice.jpa.entities.TopicEntity;

import java.util.List;
import java.util.UUID;

// ARQUITECTURA: Handler de query — interfaz con Result sealed y contrato query()
public interface GetTopicsByCourseQuery {

    sealed interface Result {
        record Success(List<TopicEntity> topics) implements Result {}
        record CourseNotFound() implements Result {}
    }

    Result query(UUID courseId);
}
