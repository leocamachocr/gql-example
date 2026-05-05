package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.GetCommentsQuery;
import dev.leocamacho.topicpractice.jpa.repositories.CommentRepository;
import dev.leocamacho.topicpractice.jpa.repositories.CommentThreadRepository;
import org.springframework.stereotype.Component;

@Component
public class GetCommentsQueryImpl implements GetCommentsQuery {

    private final CommentThreadRepository commentThreadRepository;
    private final CommentRepository commentRepository;

    public GetCommentsQueryImpl(CommentThreadRepository commentThreadRepository,
                                CommentRepository commentRepository) {
        this.commentThreadRepository = commentThreadRepository;
        this.commentRepository = commentRepository;
    }

    @Override
    public Result query(Command command) {
        var thread = commentThreadRepository.findByTargetTypeAndTargetId(
                command.targetType(), command.targetId());
        if (thread.isEmpty()) return new Result.ThreadNotFound();
        return new Result.Success(
                commentRepository.findByThreadAndParentCommentIsNullOrderByCreatedAtDesc(thread.get()));
    }
}
