package dev.leocamacho.topicpractice.jpa.repositories;

import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.jpa.entities.KarmaVoteEntity;
import dev.leocamacho.topicpractice.jpa.entities.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KarmaVoteRepository extends JpaRepository<KarmaVoteEntity, UUID> {

    Optional<KarmaVoteEntity> findByCommentAndVoter(CommentEntity comment, UserEntity voter);

    @Query("SELECT kv FROM KarmaVoteEntity kv WHERE kv.comment.id IN :commentIds")
    List<KarmaVoteEntity> findByCommentIds(@Param("commentIds") Collection<UUID> commentIds);
}
