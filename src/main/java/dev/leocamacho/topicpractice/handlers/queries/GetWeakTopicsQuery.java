package dev.leocamacho.topicpractice.handlers.queries;

import dev.leocamacho.topicpractice.jpa.entities.TopicProgressEntity;

import java.util.List;
import java.util.UUID;

// ARQUITECTURA: Handler de query — interfaz con Result sealed y contrato query()
public interface GetWeakTopicsQuery {

    sealed interface Result {
        record Success(List<TopicProgressEntity> topics) implements Result {}
        record UserNotFound() implements Result {}
    }

    Result query(UUID userId);
}
