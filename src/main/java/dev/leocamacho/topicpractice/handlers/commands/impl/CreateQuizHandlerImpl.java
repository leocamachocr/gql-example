package dev.leocamacho.topicpractice.handlers.commands.impl;

import dev.leocamacho.topicpractice.handlers.commands.CreateQuizHandler;
import dev.leocamacho.topicpractice.jpa.entities.QuizEntity;
import dev.leocamacho.topicpractice.jpa.entities.QuizQuestionEntity;
import dev.leocamacho.topicpractice.jpa.repositories.CourseRepository;
import dev.leocamacho.topicpractice.jpa.repositories.QuestionRepository;
import dev.leocamacho.topicpractice.jpa.repositories.QuizQuestionRepository;
import dev.leocamacho.topicpractice.jpa.repositories.QuizRepository;
import dev.leocamacho.topicpractice.jpa.repositories.TopicRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Component
public class CreateQuizHandlerImpl implements CreateQuizHandler {

    private final CourseRepository courseRepository;
    private final TopicRepository topicRepository;
    private final QuestionRepository questionRepository;
    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;

    public CreateQuizHandlerImpl(CourseRepository courseRepository,
                                TopicRepository topicRepository,
                                QuestionRepository questionRepository,
                                QuizRepository quizRepository,
                                QuizQuestionRepository quizQuestionRepository) {
        this.courseRepository = courseRepository;
        this.topicRepository = topicRepository;
        this.questionRepository = questionRepository;
        this.quizRepository = quizRepository;
        this.quizQuestionRepository = quizQuestionRepository;
    }

    @Override
    public Result handle(Command command) {
        // Validar que la cantidad de preguntas sea válida
        if (command.questionCount() == null || command.questionCount() <= 0) {
            return new Result.InvalidQuestionCount();
        }

        // Verificar que el curso existe
        if (!courseRepository.existsById(command.courseId())) {
            return new Result.CourseNotFound();
        }

        // Verificar que el tema existe y pertenece al curso
        var topic = topicRepository.findById(command.topicId()).orElse(null);
        if (topic == null || !topic.getCourse().getId().equals(command.courseId())) {
            return new Result.TopicNotFound();
        }

        // Obtener todas las preguntas del tema
        var allQuestions = questionRepository.findByTopicId(command.topicId());

        // Verificar que hay suficientes preguntas
        if (allQuestions.size() < command.questionCount()) {
            return new Result.InsufficientQuestions();
        }

        // Seleccionar preguntas aleatoriamente
        Collections.shuffle(allQuestions);
        var selectedQuestions = allQuestions.subList(0, command.questionCount());

        // Crear el quiz
        var quiz = new QuizEntity();
        quiz.setCourse(topic.getCourse());
        quiz.setTopic(topic);
        quiz.setQuestionCount(command.questionCount());
        quiz.setCreatedAt(LocalDateTime.now());

        var savedQuiz = quizRepository.save(quiz);

        // Asociar las preguntas al quiz manteniendo el orden
        for (int i = 0; i < selectedQuestions.size(); i++) {
            var quizQuestion = new QuizQuestionEntity();
            quizQuestion.setQuiz(savedQuiz);
            quizQuestion.setQuestion(selectedQuestions.get(i));
            quizQuestion.setPosition(i);
            quizQuestionRepository.save(quizQuestion);
        }

        return new Result.Success(savedQuiz);
    }
}

