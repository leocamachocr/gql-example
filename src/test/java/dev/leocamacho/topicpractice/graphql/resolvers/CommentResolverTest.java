package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.handlers.commands.PostCommentHandler;
import dev.leocamacho.topicpractice.handlers.commands.VoteKarmaHandler;
import dev.leocamacho.topicpractice.handlers.queries.GetCommentsQuery;
import dev.leocamacho.topicpractice.handlers.queries.GetRepliesQuery;
import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class CommentResolverTest {

    @Autowired
    private ExecutionGraphQlService graphQlService;

    private GraphQlTester graphQlTester;

    @BeforeEach
    void setup() {
        graphQlTester = ExecutionGraphQlServiceTester.create(graphQlService);
    }

    @MockitoBean
    private GetCommentsQuery getCommentsQuery;

    @MockitoBean
    private GetRepliesQuery getRepliesQuery;

    @MockitoBean
    private PostCommentHandler postCommentHandler;

    @MockitoBean
    private VoteKarmaHandler voteKarmaHandler;

    @Test
    void getComments_retorna_comentarios_raiz_cuando_hilo_existe() {
        var comment = new CommentEntity();
        comment.setId(UUID.randomUUID());
        comment.setContent("Excelente pregunta");
        comment.setAuthorDisplayName("Juan");
        comment.setCreatedAt(LocalDateTime.now());

        when(getCommentsQuery.query(any()))
                .thenReturn(new GetCommentsQuery.Result.Success(List.of(comment)));

        graphQlTester.document("""
                query {
                    getComments(targetType: QUESTION, targetId: "%s") {
                        id
                        content
                    }
                }
                """.formatted(UUID.randomUUID()))
                .execute()
                .path("getComments[0].content").entity(String.class).isEqualTo("Excelente pregunta");
    }

    @Test
    void getComments_retorna_lista_vacia_cuando_hilo_no_existe() {
        when(getCommentsQuery.query(any()))
                .thenReturn(new GetCommentsQuery.Result.ThreadNotFound());

        graphQlTester.document("""
                query {
                    getComments(targetType: QUESTION, targetId: "%s") {
                        id
                        content
                    }
                }
                """.formatted(UUID.randomUUID()))
                .execute()
                .path("getComments").entityList(Object.class).hasSize(0);
    }

    @Test
    void getReplies_retorna_replies_cuando_padre_existe() {
        var reply = new CommentEntity();
        reply.setId(UUID.randomUUID());
        reply.setContent("Totalmente de acuerdo");
        reply.setAuthorDisplayName("Ana");
        reply.setCreatedAt(LocalDateTime.now());

        when(getRepliesQuery.query(any()))
                .thenReturn(new GetRepliesQuery.Result.Success(List.of(reply)));

        graphQlTester.document("""
                query {
                    getReplies(parentCommentId: "%s") {
                        id
                        content
                    }
                }
                """.formatted(UUID.randomUUID()))
                .execute()
                .path("getReplies[0].content").entity(String.class).isEqualTo("Totalmente de acuerdo");
    }

    @Test
    void postComment_retorna_comentario_creado() {
        var comment = new CommentEntity();
        comment.setId(UUID.randomUUID());
        comment.setContent("Mi primer comentario");
        comment.setAuthorDisplayName("Leo");
        comment.setCreatedAt(LocalDateTime.now());

        when(postCommentHandler.handle(any()))
                .thenReturn(new PostCommentHandler.Result.Success(comment));

        graphQlTester.document("""
                mutation {
                    postComment(input: {
                        targetType: QUESTION,
                        targetId: "%s",
                        authorId: "%s",
                        authorDisplayName: "Leo",
                        content: "Mi primer comentario"
                    }) {
                        id
                        content
                    }
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID()))
                .execute()
                .path("postComment.content").entity(String.class).isEqualTo("Mi primer comentario");
    }

    @Test
    void postComment_retorna_error_cuando_contenido_invalido() {
        when(postCommentHandler.handle(any()))
                .thenReturn(new PostCommentHandler.Result.ContentInvalid());

        graphQlTester.document("""
                mutation {
                    postComment(input: {
                        targetType: QUESTION,
                        targetId: "%s",
                        authorId: "%s",
                        authorDisplayName: "Leo",
                        content: ""
                    }) {
                        id
                    }
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID()))
                .execute()
                .errors()
                .satisfy(errors -> {
                    var error = errors.stream()
                            .filter(e -> e.getExtensions() != null &&
                                    "COMMENT_CONTENT_INVALID".equals(e.getExtensions().get("code")))
                            .findFirst();
                    org.assertj.core.api.Assertions.assertThat(error).isPresent();
                });
    }

    @Test
    void getReplies_retorna_error_cuando_padre_no_existe() {
        when(getRepliesQuery.query(any()))
                .thenReturn(new GetRepliesQuery.Result.CommentNotFound());

        graphQlTester.document("""
                query {
                    getReplies(parentCommentId: "%s") {
                        id
                        content
                    }
                }
                """.formatted(UUID.randomUUID()))
                .execute()
                .errors()
                .satisfy(errors -> {
                    var error = errors.stream()
                            .filter(e -> e.getExtensions() != null &&
                                    "COMMENT_NOT_FOUND".equals(e.getExtensions().get("code")))
                            .findFirst();
                    org.assertj.core.api.Assertions.assertThat(error).isPresent();
                });
    }

    @Test
    void voteComment_retorna_comentario_con_voto_registrado() {
        var comment = new CommentEntity();
        comment.setId(UUID.randomUUID());
        comment.setContent("Gran aporte");
        comment.setAuthorDisplayName("Maria");
        comment.setCreatedAt(LocalDateTime.now());

        when(voteKarmaHandler.handle(any()))
                .thenReturn(new VoteKarmaHandler.Result.Voted(comment));

        graphQlTester.document("""
                mutation {
                    voteComment(input: {
                        commentId: "%s",
                        voterId: "%s",
                        value: UPVOTE
                    }) {
                        id
                        content
                    }
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID()))
                .execute()
                .path("voteComment.content").entity(String.class).isEqualTo("Gran aporte");
    }

    @Test
    void voteComment_retorna_error_cuando_self_vote() {
        when(voteKarmaHandler.handle(any()))
                .thenReturn(new VoteKarmaHandler.Result.SelfVoteNotAllowed());

        graphQlTester.document("""
                mutation {
                    voteComment(input: {
                        commentId: "%s",
                        voterId: "%s",
                        value: UPVOTE
                    }) {
                        id
                    }
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID()))
                .execute()
                .errors()
                .satisfy(errors -> {
                    var error = errors.stream()
                            .filter(e -> e.getExtensions() != null &&
                                    "SELF_VOTE_NOT_ALLOWED".equals(e.getExtensions().get("code")))
                            .findFirst();
                    org.assertj.core.api.Assertions.assertThat(error).isPresent();
                });
    }

    @Test
    void voteComment_retorna_comentario_cuando_remove() {
        var comment = new CommentEntity();
        comment.setId(UUID.randomUUID());
        comment.setContent("Buen punto");
        comment.setAuthorDisplayName("Pedro");
        comment.setCreatedAt(LocalDateTime.now());

        when(voteKarmaHandler.handle(any()))
                .thenReturn(new VoteKarmaHandler.Result.VoteRemoved(comment));

        graphQlTester.document("""
                mutation {
                    voteComment(input: {
                        commentId: "%s",
                        voterId: "%s",
                        value: REMOVE
                    }) {
                        id
                        content
                    }
                }
                """.formatted(UUID.randomUUID(), UUID.randomUUID()))
                .execute()
                .path("voteComment.content").entity(String.class).isEqualTo("Buen punto");
    }
}
