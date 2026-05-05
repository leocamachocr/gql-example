package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.GetRepliesQuery;
import dev.leocamacho.topicpractice.jpa.repositories.CommentRepository;
import org.springframework.stereotype.Component;

@Component
public class GetRepliesQueryImpl implements GetRepliesQuery {

    private final CommentRepository commentRepository;

    public GetRepliesQueryImpl(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    @Override
    public Result query(Command command) {
        var parent = commentRepository.findById(command.parentCommentId());
        if (parent.isEmpty()) return new Result.CommentNotFound();
        return new Result.Success(
                commentRepository.findByParentCommentOrderByCreatedAtDesc(parent.get()));
    }
}
