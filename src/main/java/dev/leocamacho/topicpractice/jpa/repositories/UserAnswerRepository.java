package dev.leocamacho.topicpractice.jpa.repositories;

import dev.leocamacho.topicpractice.jpa.entities.UserAnswerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserAnswerRepository extends JpaRepository<UserAnswerEntity, UUID> {

    long countByUserIdAndQuestionTopicId(UUID userId, UUID topicId);

    long countByUserIdAndQuestionTopicIdAndIsCorrectTrue(UUID userId, UUID topicId);
}
