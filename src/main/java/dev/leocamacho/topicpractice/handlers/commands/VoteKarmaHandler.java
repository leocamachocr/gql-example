package dev.leocamacho.topicpractice.handlers.commands;

import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.models.KarmaVoteValue;

import java.util.UUID;

public interface VoteKarmaHandler {

    record Command(UUID commentId, UUID voterId, KarmaVoteValue value) {}

    sealed interface Result {
        record Voted(CommentEntity comment) implements Result {}
        record VoteRemoved(CommentEntity comment) implements Result {}
        record CommentNotFound() implements Result {}
        record VoterNotFound() implements Result {}
        record SelfVoteNotAllowed() implements Result {}
    }

    Result handle(Command command);
}
