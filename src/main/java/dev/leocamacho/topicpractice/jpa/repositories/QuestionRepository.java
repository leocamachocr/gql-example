package dev.leocamacho.topicpractice.jpa.repositories;

import dev.leocamacho.topicpractice.jpa.entities.QuestionEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface QuestionRepository extends JpaRepository<QuestionEntity, UUID> {

    // GRAPHQL FEATURE: paginación cursor-based — offset calculado en el handler
    @Query("""
            SELECT q FROM QuestionEntity q
            WHERE q.topic.id = :topicId
            ORDER BY q.id
            """)
    List<QuestionEntity> findByTopicId(UUID topicId, Pageable pageable);

    long countByTopicId(UUID topicId);

    List<QuestionEntity> findByTopicId(UUID topicId);

    List<QuestionEntity> findByIdIn(List<UUID> ids);
}
