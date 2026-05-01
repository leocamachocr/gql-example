package dev.leocamacho.topicpractice.handlers.commands;

import dev.leocamacho.topicpractice.jpa.entities.QuizEntity;

import java.util.UUID;

// ARQUITECTURA: Handler de comando — crea un quiz con preguntas aleatorias del tema
public interface CreateQuizHandler {

    record Command(UUID courseId, UUID topicId, Integer questionCount) {}

    sealed interface Result {
        record Success(QuizEntity quiz) implements Result {}
        record CourseNotFound() implements Result {}
        record TopicNotFound() implements Result {}
        record InvalidQuestionCount() implements Result {}
        record InsufficientQuestions() implements Result {}
    }

    Result handle(Command command);
}
