package dev.leocamacho.topicpractice.handlers.commands.impl;

import dev.leocamacho.topicpractice.handlers.commands.PostCommentHandler;
import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.jpa.entities.CommentThreadEntity;
import dev.leocamacho.topicpractice.jpa.entities.UserEntity;
import dev.leocamacho.topicpractice.jpa.repositories.CommentRepository;
import dev.leocamacho.topicpractice.jpa.repositories.CommentThreadRepository;
import dev.leocamacho.topicpractice.jpa.repositories.UserRepository;
import dev.leocamacho.topicpractice.models.CommentTargetType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostCommentHandlerImplTest {

    @Mock private UserRepository userRepository;
    @Mock private CommentThreadRepository commentThreadRepository;
    @Mock private CommentRepository commentRepository;

    @InjectMocks
    private PostCommentHandlerImpl handler;

    private UserEntity buildUser() {
        var user = new UserEntity();
        user.setId(UUID.randomUUID());
        return user;
    }

    private CommentThreadEntity buildThread() {
        var thread = new CommentThreadEntity();
        thread.setId(UUID.randomUUID());
        return thread;
    }

    @Test
    void handle_retorna_AuthorNotFound_cuando_autor_no_existe() {
        when(userRepository.findById(any())).thenReturn(Optional.empty());

        var result = handler.handle(new PostCommentHandler.Command(
                CommentTargetType.QUESTION, UUID.randomUUID(), null,
                UUID.randomUUID(), "Leo", "Buen contenido"));

        assertThat(result).isInstanceOf(PostCommentHandler.Result.AuthorNotFound.class);
    }

    @Test
    void handle_retorna_ContentInvalid_cuando_contenido_esta_vacio() {
        var result = handler.handle(new PostCommentHandler.Command(
                CommentTargetType.QUESTION, UUID.randomUUID(), null,
                UUID.randomUUID(), "Leo", ""));

        assertThat(result).isInstanceOf(PostCommentHandler.Result.ContentInvalid.class);
    }

    @Test
    void handle_retorna_ContentInvalid_cuando_contenido_supera_2000_caracteres() {
        var contenidoLargo = "x".repeat(2001);
        var result = handler.handle(new PostCommentHandler.Command(
                CommentTargetType.QUESTION, UUID.randomUUID(), null,
                UUID.randomUUID(), "Leo", contenidoLargo));

        assertThat(result).isInstanceOf(PostCommentHandler.Result.ContentInvalid.class);
    }

    @Test
    void handle_crea_hilo_nuevo_cuando_no_existe_para_comentario_raiz() {
        var user = buildUser();
        var thread = buildThread();
        var saved = new CommentEntity();
        saved.setId(UUID.randomUUID());

        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(commentThreadRepository.findByTargetTypeAndTargetId(any(), any()))
                .thenReturn(Optional.empty());
        when(commentThreadRepository.save(any())).thenReturn(thread);
        when(commentRepository.save(any())).thenReturn(saved);

        var result = handler.handle(new PostCommentHandler.Command(
                CommentTargetType.QUESTION, UUID.randomUUID(), null,
                user.getId(), "Leo", "Buen contenido"));

        assertThat(result).isInstanceOf(PostCommentHandler.Result.Success.class);
    }

    @Test
    void handle_reutiliza_hilo_existente_para_comentario_raiz() {
        var user = buildUser();
        var thread = buildThread();
        var saved = new CommentEntity();
        saved.setId(UUID.randomUUID());

        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(commentThreadRepository.findByTargetTypeAndTargetId(any(), any()))
                .thenReturn(Optional.of(thread));
        when(commentRepository.save(any())).thenReturn(saved);

        var result = handler.handle(new PostCommentHandler.Command(
                CommentTargetType.COURSE, UUID.randomUUID(), null,
                user.getId(), "Leo", "Interesante perspectiva"));

        assertThat(result).isInstanceOf(PostCommentHandler.Result.Success.class);
    }

    @Test
    void handle_retorna_ParentCommentNotFound_cuando_padre_no_existe() {
        var user = buildUser();
        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(commentRepository.findById(any())).thenReturn(Optional.empty());

        var result = handler.handle(new PostCommentHandler.Command(
                CommentTargetType.QUESTION, UUID.randomUUID(), UUID.randomUUID(),
                user.getId(), "Leo", "Mi respuesta"));

        assertThat(result).isInstanceOf(PostCommentHandler.Result.ParentCommentNotFound.class);
    }

    @Test
    void handle_crea_reply_cuando_padre_existe() {
        var user = buildUser();
        var thread = buildThread();

        var parent = new CommentEntity();
        parent.setId(UUID.randomUUID());
        parent.setThread(thread);

        var saved = new CommentEntity();
        saved.setId(UUID.randomUUID());

        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(commentRepository.findById(parent.getId())).thenReturn(Optional.of(parent));
        when(commentRepository.save(any())).thenReturn(saved);

        var result = handler.handle(new PostCommentHandler.Command(
                CommentTargetType.QUESTION, UUID.randomUUID(), parent.getId(),
                user.getId(), "Leo", "Totalmente de acuerdo"));

        assertThat(result).isInstanceOf(PostCommentHandler.Result.Success.class);
    }

    @Test
    void handle_crea_reply_de_segundo_nivel() {
        var user = buildUser();
        var thread = buildThread();

        var grandParent = new CommentEntity();
        grandParent.setId(UUID.randomUUID());
        grandParent.setThread(thread);

        var parent = new CommentEntity();
        parent.setId(UUID.randomUUID());
        parent.setThread(thread);
        parent.setParentComment(grandParent);

        var saved = new CommentEntity();
        saved.setId(UUID.randomUUID());

        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(commentRepository.findById(parent.getId())).thenReturn(Optional.of(parent));
        when(commentRepository.save(any())).thenReturn(saved);

        var result = handler.handle(new PostCommentHandler.Command(
                CommentTargetType.QUESTION, UUID.randomUUID(), parent.getId(),
                user.getId(), "Leo", "Tercer nivel de discusion"));

        assertThat(result).isInstanceOf(PostCommentHandler.Result.Success.class);
    }
}
