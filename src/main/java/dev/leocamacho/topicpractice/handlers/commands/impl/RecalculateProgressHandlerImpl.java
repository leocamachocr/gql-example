package dev.leocamacho.topicpractice.handlers.commands.impl;

import dev.leocamacho.topicpractice.handlers.commands.RecalculateProgressHandler;
import dev.leocamacho.topicpractice.jpa.entities.TopicEntity;
import dev.leocamacho.topicpractice.jpa.entities.TopicProgressEntity;
import dev.leocamacho.topicpractice.jpa.entities.UserEntity;
import dev.leocamacho.topicpractice.jpa.repositories.TopicProgressRepository;
import dev.leocamacho.topicpractice.jpa.repositories.TopicRepository;
import dev.leocamacho.topicpractice.jpa.repositories.UserAnswerRepository;
import dev.leocamacho.topicpractice.jpa.repositories.UserRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Sinks;

// ARQUITECTURA: Handler interno compuesto — no expuesto a resolvers GraphQL
@Component
public class RecalculateProgressHandlerImpl implements RecalculateProgressHandler {

    // GRAPHQL FEATURE: topicProgressUpdated — Sink para emitir eventos de suscripción
    private final Sinks.Many<TopicProgressEntity> progressSink =
            Sinks.many().multicast().onBackpressureBuffer();

    private final TopicProgressRepository progressRepository;
    private final UserAnswerRepository userAnswerRepository;
    private final UserRepository userRepository;
    private final TopicRepository topicRepository;

    public RecalculateProgressHandlerImpl(TopicProgressRepository progressRepository,
                                          UserAnswerRepository userAnswerRepository,
                                          UserRepository userRepository,
                                          TopicRepository topicRepository) {
        this.progressRepository = progressRepository;
        this.userAnswerRepository = userAnswerRepository;
        this.userRepository = userRepository;
        this.topicRepository = topicRepository;
    }

    @Override
    public Result handle(Command command) {
        var user = userRepository.findById(command.userId()).orElseThrow();
        var topic = topicRepository.findById(command.topicId()).orElseThrow();

        var total = userAnswerRepository.countByUserIdAndQuestionTopicId(
                command.userId(), command.topicId());
        var correct = userAnswerRepository.countByUserIdAndQuestionTopicIdAndIsCorrectTrue(
                command.userId(), command.topicId());

        int masteryScore = total > 0 ? (int) ((correct * 100) / total) : 0;

        // upsert de TopicProgressEntity
        var progress = progressRepository
                .findByUserIdAndTopicId(command.userId(), command.topicId())
                .orElseGet(() -> createNewProgress(user, topic));

        progress.setCorrectAnswers((int) correct);
        progress.setTotalAnswers((int) total);
        progress.setMasteryScore(masteryScore);

        var saved = progressRepository.save(progress);

        // emite evento para suscripciones activas
        progressSink.tryEmitNext(saved);

        return new Result.Success(saved);
    }

    private TopicProgressEntity createNewProgress(UserEntity user, TopicEntity topic) {
        var p = new TopicProgressEntity();
        p.setUser(user);
        p.setTopic(topic);
        return p;
    }

    public Sinks.Many<TopicProgressEntity> getProgressSink() {
        return progressSink;
    }
}
