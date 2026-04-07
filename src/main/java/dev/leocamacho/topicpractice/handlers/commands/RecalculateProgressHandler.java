package dev.leocamacho.topicpractice.handlers.commands;

import dev.leocamacho.topicpractice.jpa.entities.TopicProgressEntity;

import java.util.UUID;

// ARQUITECTURA: Handler interno — compuesto por AnswerQuestionHandlerImpl
// No es accesible directamente desde resolvers GraphQL
public interface RecalculateProgressHandler {

    record Command(UUID userId, UUID topicId) {}

    sealed interface Result {
        record Success(TopicProgressEntity progress) implements Result {}
    }

    Result handle(Command command);
}
