package dev.leocamacho.topicpractice.jpa.repositories;

import dev.leocamacho.topicpractice.jpa.entities.TopicProgressEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TopicProgressRepository extends JpaRepository<TopicProgressEntity, UUID> {

    Optional<TopicProgressEntity> findByUserIdAndTopicId(UUID userId, UUID topicId);

    // GRAPHQL FEATURE: getWeakTopics — filtra por masteryScore ≤ 40 (nivel LOW)
    List<TopicProgressEntity> findByUserIdAndMasteryScoreLessThanEqual(UUID userId, int maxScore);

    boolean existsByUserId(UUID userId);
}
