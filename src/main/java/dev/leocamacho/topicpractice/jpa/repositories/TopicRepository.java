package dev.leocamacho.topicpractice.jpa.repositories;

import dev.leocamacho.topicpractice.jpa.entities.TopicEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TopicRepository extends JpaRepository<TopicEntity, UUID> {

    boolean existsByCourseId(UUID courseId);

    List<TopicEntity> findByCourseId(UUID courseId);

    List<TopicEntity> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String nameTerm, String descriptionTerm);
}
