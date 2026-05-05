package dev.leocamacho.topicpractice.handlers.commands.impl;

import dev.leocamacho.topicpractice.handlers.commands.VoteKarmaHandler;
import dev.leocamacho.topicpractice.jpa.entities.KarmaVoteEntity;
import dev.leocamacho.topicpractice.jpa.repositories.CommentRepository;
import dev.leocamacho.topicpractice.jpa.repositories.KarmaVoteRepository;
import dev.leocamacho.topicpractice.jpa.repositories.UserRepository;
import dev.leocamacho.topicpractice.models.KarmaVoteValue;
import org.springframework.stereotype.Component;

@Component
public class VoteKarmaHandlerImpl implements VoteKarmaHandler {

    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final KarmaVoteRepository karmaVoteRepository;

    public VoteKarmaHandlerImpl(CommentRepository commentRepository,
                                UserRepository userRepository,
                                KarmaVoteRepository karmaVoteRepository) {
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.karmaVoteRepository = karmaVoteRepository;
    }

    @Override
    public Result handle(Command command) {
        var comment = commentRepository.findById(command.commentId());
        if (comment.isEmpty()) return new Result.CommentNotFound();

        var voter = userRepository.findById(command.voterId());
        if (voter.isEmpty()) return new Result.VoterNotFound();

        if (comment.get().getAuthorId().equals(command.voterId())) {
            return new Result.SelfVoteNotAllowed();
        }

        if (command.value() == KarmaVoteValue.REMOVE) {
            karmaVoteRepository.findByCommentAndVoter(comment.get(), voter.get())
                    .ifPresent(karmaVoteRepository::delete);
            return new Result.VoteRemoved(comment.get());
        }

        var existingVote = karmaVoteRepository.findByCommentAndVoter(comment.get(), voter.get());
        if (existingVote.isPresent()) {
            existingVote.get().setValue(command.value() == KarmaVoteValue.UPVOTE ? 1 : -1);
            karmaVoteRepository.save(existingVote.get());
        } else {
            var vote = new KarmaVoteEntity();
            vote.setComment(comment.get());
            vote.setVoter(voter.get());
            vote.setValue(command.value() == KarmaVoteValue.UPVOTE ? 1 : -1);
            karmaVoteRepository.save(vote);
        }

        return new Result.Voted(comment.get());
    }
}
