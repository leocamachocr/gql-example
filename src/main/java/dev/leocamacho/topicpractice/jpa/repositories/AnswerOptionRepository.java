package dev.leocamacho.topicpractice.jpa.repositories;

import dev.leocamacho.topicpractice.jpa.entities.AnswerOptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AnswerOptionRepository extends JpaRepository<AnswerOptionEntity, UUID> {

    List<AnswerOptionEntity> findByQuestionId(UUID questionId);

    // GRAPHQL FEATURE: batch loading de opciones — evita N+1 en QuestionResolver
    List<AnswerOptionEntity> findByQuestionIdIn(List<UUID> questionIds);
}
