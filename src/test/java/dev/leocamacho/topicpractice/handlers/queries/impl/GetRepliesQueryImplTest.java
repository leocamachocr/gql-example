package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.GetRepliesQuery;
import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.jpa.repositories.CommentRepository;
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
class GetRepliesQueryImplTest {

    @Mock private CommentRepository commentRepository;

    @InjectMocks
    private GetRepliesQueryImpl handler;

    @Test
    void query_retorna_CommentNotFound_cuando_padre_no_existe() {
        when(commentRepository.findById(any())).thenReturn(Optional.empty());

        var result = handler.query(new GetRepliesQuery.Command(UUID.randomUUID()));

        assertThat(result).isInstanceOf(GetRepliesQuery.Result.CommentNotFound.class);
    }

    @Test
    void query_retorna_replies_cuando_padre_existe() {
        var parent = new CommentEntity();
        parent.setId(UUID.randomUUID());

        var reply1 = new CommentEntity();
        reply1.setId(UUID.randomUUID());
        var reply2 = new CommentEntity();
        reply2.setId(UUID.randomUUID());

        when(commentRepository.findById(parent.getId())).thenReturn(Optional.of(parent));
        when(commentRepository.findByParentCommentOrderByCreatedAtDesc(parent))
                .thenReturn(List.of(reply1, reply2));

        var result = handler.query(new GetRepliesQuery.Command(parent.getId()));

        assertThat(result).isInstanceOf(GetRepliesQuery.Result.Success.class);
        assertThat(((GetRepliesQuery.Result.Success) result).replies())
                .containsExactly(reply1, reply2);
    }

    @Test
    void query_retorna_lista_vacia_cuando_padre_existe_pero_sin_replies() {
        var parent = new CommentEntity();
        parent.setId(UUID.randomUUID());

        when(commentRepository.findById(parent.getId())).thenReturn(Optional.of(parent));
        when(commentRepository.findByParentCommentOrderByCreatedAtDesc(parent))
                .thenReturn(List.of());

        var result = handler.query(new GetRepliesQuery.Command(parent.getId()));

        assertThat(result).isInstanceOf(GetRepliesQuery.Result.Success.class);
        assertThat(((GetRepliesQuery.Result.Success) result).replies()).isEmpty();
    }
}
