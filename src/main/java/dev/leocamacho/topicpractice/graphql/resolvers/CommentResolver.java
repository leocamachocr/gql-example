package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.graphql.types.PostCommentInput;
import dev.leocamacho.topicpractice.graphql.types.VoteCommentInput;
import dev.leocamacho.topicpractice.handlers.commands.PostCommentHandler;
import dev.leocamacho.topicpractice.handlers.commands.VoteKarmaHandler;
import dev.leocamacho.topicpractice.handlers.queries.GetCommentsQuery;
import dev.leocamacho.topicpractice.handlers.queries.GetRepliesQuery;
import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.jpa.entities.KarmaVoteEntity;
import dev.leocamacho.topicpractice.jpa.repositories.CommentRepository;
import dev.leocamacho.topicpractice.jpa.repositories.KarmaVoteRepository;
import dev.leocamacho.topicpractice.models.BaseException;
import dev.leocamacho.topicpractice.models.CommentTargetType;
import dev.leocamacho.topicpractice.models.ErrorCode;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
public class CommentResolver {

    private final GetCommentsQuery getCommentsQuery;
    private final GetRepliesQuery getRepliesQuery;
    private final PostCommentHandler postCommentHandler;
    private final VoteKarmaHandler voteKarmaHandler;
    private final CommentRepository commentRepository;
    private final KarmaVoteRepository karmaVoteRepository;

    public CommentResolver(GetCommentsQuery getCommentsQuery,
                           GetRepliesQuery getRepliesQuery,
                           PostCommentHandler postCommentHandler,
                           VoteKarmaHandler voteKarmaHandler,
                           CommentRepository commentRepository,
                           KarmaVoteRepository karmaVoteRepository) {
        this.getCommentsQuery = getCommentsQuery;
        this.getRepliesQuery = getRepliesQuery;
        this.postCommentHandler = postCommentHandler;
        this.voteKarmaHandler = voteKarmaHandler;
        this.commentRepository = commentRepository;
        this.karmaVoteRepository = karmaVoteRepository;
    }

    @QueryMapping
    public List<CommentEntity> getComments(@Argument CommentTargetType targetType,
                                           @Argument UUID targetId) {
        var command = new GetCommentsQuery.Command(targetType, targetId);
        return switch (getCommentsQuery.query(command)) {
            case GetCommentsQuery.Result.Success s -> s.comments();
            case GetCommentsQuery.Result.ThreadNotFound ignored -> List.of();
        };
    }

    @QueryMapping
    public List<CommentEntity> getReplies(@Argument UUID parentCommentId) {
        var command = new GetRepliesQuery.Command(parentCommentId);
        return switch (getRepliesQuery.query(command)) {
            case GetRepliesQuery.Result.Success s -> s.replies();
            case GetRepliesQuery.Result.CommentNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.COMMENT_NOT_FOUND).build();
        };
    }

    @MutationMapping
    public CommentEntity postComment(@Argument PostCommentInput input) {
        var command = new PostCommentHandler.Command(
                input.targetType(), input.targetId(), input.parentCommentId(),
                input.authorId(), input.authorDisplayName(), input.content());
        return switch (postCommentHandler.handle(command)) {
            case PostCommentHandler.Result.Success s -> s.comment();
            case PostCommentHandler.Result.ParentCommentNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.COMMENT_NOT_FOUND).build();
            case PostCommentHandler.Result.AuthorNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.USER_NOT_FOUND).build();
            case PostCommentHandler.Result.ContentInvalid ignored ->
                throw BaseException.builder().code(ErrorCode.COMMENT_CONTENT_INVALID).build();
        };
    }

    @MutationMapping
    public CommentEntity voteComment(@Argument VoteCommentInput input) {
        var command = new VoteKarmaHandler.Command(
                input.commentId(), input.voterId(), input.value());
        return switch (voteKarmaHandler.handle(command)) {
            case VoteKarmaHandler.Result.Voted v -> v.comment();
            case VoteKarmaHandler.Result.VoteRemoved r -> r.comment();
            case VoteKarmaHandler.Result.CommentNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.COMMENT_NOT_FOUND).build();
            case VoteKarmaHandler.Result.VoterNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.USER_NOT_FOUND).build();
            case VoteKarmaHandler.Result.SelfVoteNotAllowed ignored ->
                throw BaseException.builder().code(ErrorCode.SELF_VOTE_NOT_ALLOWED).build();
        };
    }

    @BatchMapping(typeName = "Comment", field = "replies")
    public Map<CommentEntity, List<CommentEntity>> replies(List<CommentEntity> comments) {
        var ids = comments.stream().map(CommentEntity::getId).toList();
        var allReplies = commentRepository.findByParentCommentIdInOrderByCreatedAtDesc(ids);
        var byParentId = allReplies.stream()
                .collect(Collectors.groupingBy(CommentEntity::getParentCommentId));
        return comments.stream().collect(Collectors.toMap(
                c -> c,
                c -> byParentId.getOrDefault(c.getId(), List.of())));
    }

    @BatchMapping(typeName = "Comment", field = "karma")
    public Map<CommentEntity, Integer> karma(List<CommentEntity> comments) {
        var ids = comments.stream().map(CommentEntity::getId).toList();
        var votes = karmaVoteRepository.findByCommentIds(ids);
        var sumByCommentId = votes.stream()
                .collect(Collectors.groupingBy(
                        kv -> kv.getComment().getId(),
                        Collectors.summingInt(KarmaVoteEntity::getValue)));
        return comments.stream().collect(Collectors.toMap(
                c -> c,
                c -> sumByCommentId.getOrDefault(c.getId(), 0)));
    }

    @BatchMapping(typeName = "Comment", field = "upvotes")
    public Map<CommentEntity, Integer> upvotes(List<CommentEntity> comments) {
        var ids = comments.stream().map(CommentEntity::getId).toList();
        var votes = karmaVoteRepository.findByCommentIds(ids);
        var countByCommentId = votes.stream()
                .filter(kv -> kv.getValue() > 0)
                .collect(Collectors.groupingBy(
                        kv -> kv.getComment().getId(),
                        Collectors.summingInt(kv -> 1)));
        return comments.stream().collect(Collectors.toMap(
                c -> c,
                c -> countByCommentId.getOrDefault(c.getId(), 0)));
    }

    @BatchMapping(typeName = "Comment", field = "downvotes")
    public Map<CommentEntity, Integer> downvotes(List<CommentEntity> comments) {
        var ids = comments.stream().map(CommentEntity::getId).toList();
        var votes = karmaVoteRepository.findByCommentIds(ids);
        var countByCommentId = votes.stream()
                .filter(kv -> kv.getValue() < 0)
                .collect(Collectors.groupingBy(
                        kv -> kv.getComment().getId(),
                        Collectors.summingInt(kv -> 1)));
        return comments.stream().collect(Collectors.toMap(
                c -> c,
                c -> countByCommentId.getOrDefault(c.getId(), 0)));
    }
}
