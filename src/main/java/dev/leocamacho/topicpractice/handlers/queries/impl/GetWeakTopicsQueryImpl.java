package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.GetWeakTopicsQuery;
import dev.leocamacho.topicpractice.jpa.repositories.TopicProgressRepository;
import dev.leocamacho.topicpractice.jpa.repositories.UserRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

// GRAPHQL FEATURE: getWeakTopics — devuelve tópicos con masteryScore ≤ 40 (nivel LOW)
@Component
public class GetWeakTopicsQueryImpl implements GetWeakTopicsQuery {

    private final TopicProgressRepository progressRepository;
    private final UserRepository userRepository;

    public GetWeakTopicsQueryImpl(TopicProgressRepository progressRepository,
                                  UserRepository userRepository) {
        this.progressRepository = progressRepository;
        this.userRepository = userRepository;
    }

    @Override
    public Result query(UUID userId) {
        if (!userRepository.existsById(userId)) return new Result.UserNotFound();
        var weak = progressRepository.findByUserIdAndMasteryScoreLessThanEqual(userId, 40);
        return new Result.Success(weak);
    }
}
