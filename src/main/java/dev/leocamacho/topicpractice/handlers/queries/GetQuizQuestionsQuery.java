package dev.leocamacho.topicpractice.handlers.queries;

import dev.leocamacho.topicpractice.jpa.entities.QuestionEntity;

import java.util.List;
import java.util.UUID;

// ARQUITECTURA: Query handler — obtiene las preguntas de un quiz ordenadas
public interface GetQuizQuestionsQuery {

    Result query(UUID quizId);

    sealed interface Result {
        record Success(List<QuestionEntity> questions) implements Result {}
        record QuizNotFound() implements Result {}
    }
}
