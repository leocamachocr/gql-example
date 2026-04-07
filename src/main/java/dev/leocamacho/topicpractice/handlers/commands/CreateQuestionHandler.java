package dev.leocamacho.topicpractice.handlers.commands;

import dev.leocamacho.topicpractice.jpa.entities.QuestionEntity;
import dev.leocamacho.topicpractice.jpa.entities.QuestionType;

import java.util.List;
import java.util.UUID;

// ARQUITECTURA: Handler de comando — interfaz con Command, Result sealed y contrato handle()
public interface CreateQuestionHandler {

    record AnswerOptionInput(String content, boolean isCorrect) {}

    record Command(String content, QuestionType type, UUID topicId,
                   List<AnswerOptionInput> options) {}

    sealed interface Result {
        record Success(QuestionEntity question) implements Result {}
        record TopicNotFound() implements Result {}
        // debe tener exactamente 1 opción correcta
        record NoCorrectOption() implements Result {}
    }

    Result handle(Command command);
}
