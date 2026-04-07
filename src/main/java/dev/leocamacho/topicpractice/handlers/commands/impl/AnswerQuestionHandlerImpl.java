package dev.leocamacho.topicpractice.handlers.commands.impl;

import dev.leocamacho.topicpractice.handlers.commands.AnswerQuestionHandler;
import dev.leocamacho.topicpractice.handlers.commands.RecalculateProgressHandler;
import dev.leocamacho.topicpractice.jpa.entities.UserAnswerEntity;
import dev.leocamacho.topicpractice.jpa.repositories.AnswerOptionRepository;
import dev.leocamacho.topicpractice.jpa.repositories.QuestionRepository;
import dev.leocamacho.topicpractice.jpa.repositories.UserAnswerRepository;
import dev.leocamacho.topicpractice.jpa.repositories.UserRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

// ARQUITECTURA: Implementación con un único método público — compone RecalculateProgressHandler
@Component
public class AnswerQuestionHandlerImpl implements AnswerQuestionHandler {

    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final AnswerOptionRepository answerOptionRepository;
    private final UserAnswerRepository userAnswerRepository;
    private final RecalculateProgressHandler recalculateProgressHandler;

    public AnswerQuestionHandlerImpl(UserRepository userRepository,
                                     QuestionRepository questionRepository,
                                     AnswerOptionRepository answerOptionRepository,
                                     UserAnswerRepository userAnswerRepository,
                                     RecalculateProgressHandler recalculateProgressHandler) {
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.answerOptionRepository = answerOptionRepository;
        this.userAnswerRepository = userAnswerRepository;
        this.recalculateProgressHandler = recalculateProgressHandler;
    }

    @Override
    public Result handle(Command command) {
        var user = userRepository.findById(command.userId());
        if (user.isEmpty()) return new Result.UserNotFound();

        var question = questionRepository.findById(command.questionId());
        if (question.isEmpty()) return new Result.QuestionNotFound();

        var selectedOption = answerOptionRepository.findById(command.selectedOptionId());
        if (selectedOption.isEmpty()) return new Result.InvalidOption();

        // verifica que la opción pertenece a esta pregunta
        if (!selectedOption.get().getQuestion().getId().equals(question.get().getId())) {
            return new Result.InvalidOption();
        }

        var answer = new UserAnswerEntity();
        answer.setUser(user.get());
        answer.setQuestion(question.get());
        answer.setSelectedOption(selectedOption.get());
        answer.setCorrect(selectedOption.get().isCorrect());
        answer.setAnsweredAt(LocalDateTime.now());

        var saved = userAnswerRepository.save(answer);

        // composición de handlers — recalcula progreso del tópico
        var progressResult = recalculateProgressHandler.handle(
                new RecalculateProgressHandler.Command(
                        command.userId(),
                        question.get().getTopic().getId()));

        var progress = ((RecalculateProgressHandler.Result.Success) progressResult).progress();

        return new Result.Success(saved, progress);
    }
}
