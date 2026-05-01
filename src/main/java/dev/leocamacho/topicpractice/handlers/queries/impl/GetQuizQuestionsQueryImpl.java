package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.GetQuizQuestionsQuery;
import dev.leocamacho.topicpractice.jpa.repositories.QuizQuestionRepository;
import dev.leocamacho.topicpractice.jpa.repositories.QuizRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class GetQuizQuestionsQueryImpl implements GetQuizQuestionsQuery {

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;

    public GetQuizQuestionsQueryImpl(QuizRepository quizRepository,
                                     QuizQuestionRepository quizQuestionRepository) {
        this.quizRepository = quizRepository;
        this.quizQuestionRepository = quizQuestionRepository;
    }

    @Override
    public Result query(UUID quizId) {
        // Verificar que el quiz existe
        if (!quizRepository.existsById(quizId)) {
            return new Result.QuizNotFound();
        }

        // Obtener las preguntas del quiz ordenadas por posición
        var quizQuestions = quizQuestionRepository.findByQuizId(quizId);
        var questions = quizQuestions.stream()
                .map(qq -> qq.getQuestion())
                .toList();

        return new Result.Success(questions);
    }
}
