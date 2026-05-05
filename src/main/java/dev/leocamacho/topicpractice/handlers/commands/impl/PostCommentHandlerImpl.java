package dev.leocamacho.topicpractice.handlers.commands.impl;

import dev.leocamacho.topicpractice.handlers.commands.PostCommentHandler;
import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.jpa.entities.CommentThreadEntity;
import dev.leocamacho.topicpractice.jpa.repositories.CommentRepository;
import dev.leocamacho.topicpractice.jpa.repositories.CommentThreadRepository;
import dev.leocamacho.topicpractice.jpa.repositories.UserRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class PostCommentHandlerImpl implements PostCommentHandler {

    private final UserRepository userRepository;
    private final CommentThreadRepository commentThreadRepository;
    private final CommentRepository commentRepository;

    public PostCommentHandlerImpl(UserRepository userRepository,
                                  CommentThreadRepository commentThreadRepository,
                                  CommentRepository commentRepository) {
        this.userRepository = userRepository;
        this.commentThreadRepository = commentThreadRepository;
        this.commentRepository = commentRepository;
    }

    @Override
    public Result handle(Command command) {
        if (command.content() == null || command.content().isBlank() ||
                command.content().length() > 2000) {
            return new Result.ContentInvalid();
        }

        var author = userRepository.findById(command.authorId());
        if (author.isEmpty()) return new Result.AuthorNotFound();

        var comment = new CommentEntity();
        comment.setAuthor(author.get());
        comment.setAuthorDisplayName(command.authorDisplayName());
        comment.setContent(command.content());
        comment.setCreatedAt(LocalDateTime.now());

        if (command.parentCommentId() != null) {
            var parent = commentRepository.findById(command.parentCommentId());
            if (parent.isEmpty()) return new Result.ParentCommentNotFound();
            comment.setParentComment(parent.get());
            comment.setThread(parent.get().getThread());
        } else {
            var thread = commentThreadRepository
                    .findByTargetTypeAndTargetId(command.targetType(), command.targetId())
                    .orElseGet(() -> {
                        var newThread = new CommentThreadEntity();
                        newThread.setTargetType(command.targetType());
                        newThread.setTargetId(command.targetId());
                        return commentThreadRepository.save(newThread);
                    });
            comment.setThread(thread);
        }

        return new Result.Success(commentRepository.save(comment));
    }
}
