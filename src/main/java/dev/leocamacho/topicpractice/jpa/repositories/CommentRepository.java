package dev.leocamacho.topicpractice.jpa.repositories;

import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.jpa.entities.CommentThreadEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CommentRepository extends JpaRepository<CommentEntity, UUID> {

    List<CommentEntity> findByThreadAndParentCommentIsNullOrderByCreatedAtDesc(CommentThreadEntity thread);

    List<CommentEntity> findByParentCommentOrderByCreatedAtDesc(CommentEntity parentComment);

    @Query("SELECT c FROM CommentEntity c WHERE c.parentCommentId IN :parentCommentIds ORDER BY c.createdAt DESC")
    List<CommentEntity> findByParentCommentIdInOrderByCreatedAtDesc(@Param("parentCommentIds") Collection<UUID> parentCommentIds);
}
