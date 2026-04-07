package dev.leocamacho.topicpractice.handlers;

import dev.leocamacho.topicpractice.handlers.commands.RecalculateProgressHandler;
import dev.leocamacho.topicpractice.handlers.commands.impl.RecalculateProgressHandlerImpl;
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

// Test unitario sin Spring context — verifica cálculo correcto de masteryScore
@ExtendWith(MockitoExtension.class)
class RecalculateProgressHandlerTest {

    @Mock private TopicProgressRepository progressRepository;
    @Mock private UserAnswerRepository userAnswerRepository;
    @Mock private UserRepository userRepository;
    @Mock private TopicRepository topicRepository;

    @InjectMocks
    private RecalculateProgressHandlerImpl handler;

    @Test
    void masteryScore_se_calcula_correctamente_como_porcentaje() {
        var userId = UUID.randomUUID();
        var topicId = UUID.randomUUID();

        var user = new UserEntity();
        user.setId(userId);

        var topic = new TopicEntity();
        topic.setId(topicId);

        var existingProgress = new TopicProgressEntity();
        existingProgress.setId(UUID.randomUUID());
        existingProgress.setUser(user);
        existingProgress.setTopic(topic);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(topicRepository.findById(topicId)).thenReturn(Optional.of(topic));
        when(userAnswerRepository.countByUserIdAndQuestionTopicId(userId, topicId)).thenReturn(5L);
        when(userAnswerRepository.countByUserIdAndQuestionTopicIdAndIsCorrectTrue(userId, topicId)).thenReturn(4L);
        when(progressRepository.findByUserIdAndTopicId(userId, topicId))
                .thenReturn(Optional.of(existingProgress));
        when(progressRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = handler.handle(new RecalculateProgressHandler.Command(userId, topicId));

        assertThat(result).isInstanceOf(RecalculateProgressHandler.Result.Success.class);
        var success = (RecalculateProgressHandler.Result.Success) result;
        // 4 correctas / 5 totales = 80%
        assertThat(success.progress().getMasteryScore()).isEqualTo(80);
        assertThat(success.progress().getMasteryLevel()).isEqualTo(MasteryLevel.HIGH);
    }

    @Test
    void masteryScore_es_cero_cuando_no_hay_respuestas() {
        var userId = UUID.randomUUID();
        var topicId = UUID.randomUUID();

        var user = new UserEntity();
        user.setId(userId);

        var topic = new TopicEntity();
        topic.setId(topicId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(topicRepository.findById(topicId)).thenReturn(Optional.of(topic));
        when(userAnswerRepository.countByUserIdAndQuestionTopicId(userId, topicId)).thenReturn(0L);
        when(userAnswerRepository.countByUserIdAndQuestionTopicIdAndIsCorrectTrue(userId, topicId)).thenReturn(0L);
        when(progressRepository.findByUserIdAndTopicId(userId, topicId)).thenReturn(Optional.empty());
        when(progressRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = handler.handle(new RecalculateProgressHandler.Command(userId, topicId));

        assertThat(result).isInstanceOf(RecalculateProgressHandler.Result.Success.class);
        var success = (RecalculateProgressHandler.Result.Success) result;
        assertThat(success.progress().getMasteryScore()).isZero();
        assertThat(success.progress().getMasteryLevel()).isEqualTo(MasteryLevel.LOW);
    }
}
