package dev.leocamacho.topicpractice.jpa.entities;

import jakarta.persistence.*;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

@Entity
@Table(name = "karma_votes",
        uniqueConstraints = @UniqueConstraint(columnNames = {"comment_id", "voter_id"}))
public class KarmaVoteEntity {

    @Id
    @UuidGenerator
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comment_id", nullable = false)
    private CommentEntity comment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voter_id", nullable = false)
    private UserEntity voter;

    @Column(nullable = false)
    private int value;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public CommentEntity getComment() { return comment; }
    public void setComment(CommentEntity comment) { this.comment = comment; }

    public UserEntity getVoter() { return voter; }
    public void setVoter(UserEntity voter) { this.voter = voter; }

    public int getValue() { return value; }
    public void setValue(int value) { this.value = value; }
}
