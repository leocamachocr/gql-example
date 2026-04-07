package dev.leocamacho.topicpractice.handlers.commands;

import dev.leocamacho.topicpractice.jpa.entities.TopicProgressEntity;
import dev.leocamacho.topicpractice.jpa.entities.UserAnswerEntity;

import java.util.UUID;

// ARQUITECTURA: Handler de comando — interfaz con Command, Result sealed y contrato handle()
public interface AnswerQuestionHandler {

    record Command(UUID userId, UUID questionId, UUID selectedOptionId) {}

    sealed interface Result {
        record Success(UserAnswerEntity answer, TopicProgressEntity progress) implements Result {}
        record QuestionNotFound() implements Result {}
        record UserNotFound() implements Result {}
        // opción no pertenece a la pregunta
        record InvalidOption() implements Result {}
    }

    Result handle(Command command);
}
