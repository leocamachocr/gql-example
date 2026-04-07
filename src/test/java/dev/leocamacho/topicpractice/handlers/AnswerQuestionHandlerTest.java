package dev.leocamacho.topicpractice.handlers;

import dev.leocamacho.topicpractice.handlers.commands.AnswerQuestionHandler;
import dev.leocamacho.topicpractice.handlers.commands.RecalculateProgressHandler;
import dev.leocamacho.topicpractice.handlers.commands.impl.AnswerQuestionHandlerImpl;
import dev.leocamacho.topicpractice.jpa.entities.*;
import dev.leocamacho.topicpractice.jpa.repositories.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

// Test unitario sin Spring context — verifica los 4 posibles Result
@ExtendWith(MockitoExtension.class)
class AnswerQuestionHandlerTest {

    @Mock private UserRepository userRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private AnswerOptionRepository answerOptionRepository;
    @Mock private UserAnswerRepository userAnswerRepository;
    @Mock private RecalculateProgressHandler recalculateProgressHandler;

    @InjectMocks
    private AnswerQuestionHandlerImpl handler;

    @Test
    void handle_retorna_UserNotFound_cuando_usuario_no_existe() {
        when(userRepository.findById(any())).thenReturn(Optional.empty());

        var result = handler.handle(new AnswerQuestionHandler.Command(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()));

        assertThat(result).isInstanceOf(AnswerQuestionHandler.Result.UserNotFound.class);
    }

    @Test
    void handle_retorna_QuestionNotFound_cuando_pregunta_no_existe() {
        var user = new UserEntity();
        user.setId(UUID.randomUUID());
        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(questionRepository.findById(any())).thenReturn(Optional.empty());

        var result = handler.handle(new AnswerQuestionHandler.Command(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()));

        assertThat(result).isInstanceOf(AnswerQuestionHandler.Result.QuestionNotFound.class);
    }

    @Test
    void handle_retorna_InvalidOption_cuando_opcion_no_pertenece_a_la_pregunta() {
        var user = new UserEntity();
        user.setId(UUID.randomUUID());

        var topic = new TopicEntity();
        topic.setId(UUID.randomUUID());

        var question = new QuestionEntity();
        question.setId(UUID.randomUUID());
        question.setTopic(topic);

        var otraQuestion = new QuestionEntity();
        otraQuestion.setId(UUID.randomUUID());

        var option = new AnswerOptionEntity();
        option.setId(UUID.randomUUID());
        option.setQuestion(otraQuestion); // pertenece a otra pregunta

        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(questionRepository.findById(any())).thenReturn(Optional.of(question));
        when(answerOptionRepository.findById(any())).thenReturn(Optional.of(option));

        var result = handler.handle(new AnswerQuestionHandler.Command(
                user.getId(), question.getId(), option.getId()));

        assertThat(result).isInstanceOf(AnswerQuestionHandler.Result.InvalidOption.class);
    }

    @Test
    void handle_retorna_Success_cuando_todos_los_datos_son_validos() {
        var user = new UserEntity();
        user.setId(UUID.randomUUID());

        var topic = new TopicEntity();
        topic.setId(UUID.randomUUID());

        var question = new QuestionEntity();
        question.setId(UUID.randomUUID());
        question.setTopic(topic);

        var option = new AnswerOptionEntity();
        option.setId(UUID.randomUUID());
        option.setCorrect(true);
        option.setQuestion(question);

        var savedAnswer = new UserAnswerEntity();
        savedAnswer.setId(UUID.randomUUID());
        savedAnswer.setCorrect(true);

        var progress = new TopicProgressEntity();
        progress.setId(UUID.randomUUID());
        progress.setMasteryScore(80);

        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(questionRepository.findById(any())).thenReturn(Optional.of(question));
        when(answerOptionRepository.findById(any())).thenReturn(Optional.of(option));
        when(userAnswerRepository.save(any())).thenReturn(savedAnswer);
        when(recalculateProgressHandler.handle(any())).thenReturn(
                new RecalculateProgressHandler.Result.Success(progress));

        var result = handler.handle(new AnswerQuestionHandler.Command(
                user.getId(), question.getId(), option.getId()));

        assertThat(result).isInstanceOf(AnswerQuestionHandler.Result.Success.class);
        var success = (AnswerQuestionHandler.Result.Success) result;
        assertThat(success.answer().isCorrect()).isTrue();
    }
}
