package dev.leocamacho.topicpractice.jpa.repositories;

import dev.leocamacho.topicpractice.jpa.entities.CommentThreadEntity;
import dev.leocamacho.topicpractice.models.CommentTargetType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CommentThreadRepository extends JpaRepository<CommentThreadEntity, UUID> {
    Optional<CommentThreadEntity> findByTargetTypeAndTargetId(CommentTargetType targetType, UUID targetId);
}
