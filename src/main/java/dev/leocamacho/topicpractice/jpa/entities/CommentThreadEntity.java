package dev.leocamacho.topicpractice.jpa.entities;

import dev.leocamacho.topicpractice.models.CommentTargetType;
import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Entity
@Table(name = "comment_threads",
        uniqueConstraints = @UniqueConstraint(columnNames = {"target_type", "target_id"}))
public class CommentThreadEntity {

    @Id
    @UuidGenerator
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 20)
    private CommentTargetType targetType;

    @Column(name = "target_id", nullable = false)
    private UUID targetId;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public CommentTargetType getTargetType() { return targetType; }
    public void setTargetType(CommentTargetType targetType) { this.targetType = targetType; }

    public UUID getTargetId() { return targetId; }
    public void setTargetId(UUID targetId) { this.targetId = targetId; }
}
