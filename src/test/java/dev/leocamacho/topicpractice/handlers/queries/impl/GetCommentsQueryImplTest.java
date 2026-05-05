package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.GetCommentsQuery;
import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.jpa.entities.CommentThreadEntity;
import dev.leocamacho.topicpractice.jpa.repositories.CommentRepository;
import dev.leocamacho.topicpractice.jpa.repositories.CommentThreadRepository;
import dev.leocamacho.topicpractice.models.CommentTargetType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetCommentsQueryImplTest {

    @Mock private CommentThreadRepository commentThreadRepository;
    @Mock private CommentRepository commentRepository;

    @InjectMocks
    private GetCommentsQueryImpl handler;

    @Test
    void query_retorna_ThreadNotFound_cuando_hilo_no_existe() {
        when(commentThreadRepository.findByTargetTypeAndTargetId(any(), any()))
                .thenReturn(Optional.empty());

        var result = handler.query(new GetCommentsQuery.Command(
                CommentTargetType.QUESTION, UUID.randomUUID()));

        assertThat(result).isInstanceOf(GetCommentsQuery.Result.ThreadNotFound.class);
    }

    @Test
    void query_retorna_lista_vacia_cuando_hilo_existe_pero_sin_comentarios() {
        var thread = new CommentThreadEntity();
        thread.setId(UUID.randomUUID());
        when(commentThreadRepository.findByTargetTypeAndTargetId(any(), any()))
                .thenReturn(Optional.of(thread));
        when(commentRepository.findByThreadAndParentCommentIsNullOrderByCreatedAtDesc(thread))
                .thenReturn(List.of());

        var result = handler.query(new GetCommentsQuery.Command(
                CommentTargetType.QUESTION, UUID.randomUUID()));

        assertThat(result).isInstanceOf(GetCommentsQuery.Result.Success.class);
        assertThat(((GetCommentsQuery.Result.Success) result).comments()).isEmpty();
    }

    @Test
    void query_retorna_comentarios_raiz_ordenados_cuando_hilo_existe() {
        var thread = new CommentThreadEntity();
        thread.setId(UUID.randomUUID());

        var comment1 = new CommentEntity();
        comment1.setId(UUID.randomUUID());
        var comment2 = new CommentEntity();
        comment2.setId(UUID.randomUUID());

        when(commentThreadRepository.findByTargetTypeAndTargetId(any(), any()))
                .thenReturn(Optional.of(thread));
        when(commentRepository.findByThreadAndParentCommentIsNullOrderByCreatedAtDesc(thread))
                .thenReturn(List.of(comment1, comment2));

        var result = handler.query(new GetCommentsQuery.Command(
                CommentTargetType.COURSE, UUID.randomUUID()));

        assertThat(result).isInstanceOf(GetCommentsQuery.Result.Success.class);
        assertThat(((GetCommentsQuery.Result.Success) result).comments())
                .containsExactly(comment1, comment2);
    }
}
