package dev.leocamacho.topicpractice.handlers.commands.impl;

import dev.leocamacho.topicpractice.handlers.commands.VoteKarmaHandler;
import dev.leocamacho.topicpractice.jpa.entities.CommentEntity;
import dev.leocamacho.topicpractice.jpa.entities.KarmaVoteEntity;
import dev.leocamacho.topicpractice.jpa.entities.UserEntity;
import dev.leocamacho.topicpractice.jpa.repositories.CommentRepository;
import dev.leocamacho.topicpractice.jpa.repositories.KarmaVoteRepository;
import dev.leocamacho.topicpractice.jpa.repositories.UserRepository;
import dev.leocamacho.topicpractice.models.KarmaVoteValue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VoteKarmaHandlerImplTest {

    @Mock private CommentRepository commentRepository;
    @Mock private UserRepository userRepository;
    @Mock private KarmaVoteRepository karmaVoteRepository;

    @InjectMocks
    private VoteKarmaHandlerImpl handler;

    private UserEntity buildUser(UUID id) {
        var user = new UserEntity();
        user.setId(id);
        return user;
    }

    private CommentEntity buildComment(UUID id, UUID authorId) {
        var author = buildUser(authorId);
        var comment = new CommentEntity();
        comment.setId(id);
        comment.setAuthor(author);
        return comment;
    }

    @Test
    void handle_retorna_CommentNotFound_cuando_comentario_no_existe() {
        when(commentRepository.findById(any())).thenReturn(Optional.empty());

        var result = handler.handle(new VoteKarmaHandler.Command(
                UUID.randomUUID(), UUID.randomUUID(), KarmaVoteValue.UPVOTE));

        assertThat(result).isInstanceOf(VoteKarmaHandler.Result.CommentNotFound.class);
    }

    @Test
    void handle_retorna_VoterNotFound_cuando_votante_no_existe() {
        var commentId = UUID.randomUUID();
        var comment = buildComment(commentId, UUID.randomUUID());
        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(userRepository.findById(any())).thenReturn(Optional.empty());

        var result = handler.handle(new VoteKarmaHandler.Command(
                commentId, UUID.randomUUID(), KarmaVoteValue.UPVOTE));

        assertThat(result).isInstanceOf(VoteKarmaHandler.Result.VoterNotFound.class);
    }

    @Test
    void handle_retorna_SelfVoteNotAllowed_cuando_autor_vota_su_propio_comentario() {
        var userId = UUID.randomUUID();
        var commentId = UUID.randomUUID();
        var comment = buildComment(commentId, userId);
        var voter = buildUser(userId);

        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(userRepository.findById(userId)).thenReturn(Optional.of(voter));

        var result = handler.handle(new VoteKarmaHandler.Command(
                commentId, userId, KarmaVoteValue.UPVOTE));

        assertThat(result).isInstanceOf(VoteKarmaHandler.Result.SelfVoteNotAllowed.class);
    }

    @Test
    void handle_registra_upvote_nuevo() {
        var authorId = UUID.randomUUID();
        var voterId = UUID.randomUUID();
        var commentId = UUID.randomUUID();
        var comment = buildComment(commentId, authorId);
        var voter = buildUser(voterId);

        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(userRepository.findById(voterId)).thenReturn(Optional.of(voter));
        when(karmaVoteRepository.findByCommentAndVoter(comment, voter)).thenReturn(Optional.empty());

        var result = handler.handle(new VoteKarmaHandler.Command(
                commentId, voterId, KarmaVoteValue.UPVOTE));

        assertThat(result).isInstanceOf(VoteKarmaHandler.Result.Voted.class);
        verify(karmaVoteRepository).save(argThat(v -> v.getValue() == 1));
    }

    @Test
    void handle_registra_downvote_nuevo() {
        var authorId = UUID.randomUUID();
        var voterId = UUID.randomUUID();
        var commentId = UUID.randomUUID();
        var comment = buildComment(commentId, authorId);
        var voter = buildUser(voterId);

        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(userRepository.findById(voterId)).thenReturn(Optional.of(voter));
        when(karmaVoteRepository.findByCommentAndVoter(comment, voter)).thenReturn(Optional.empty());

        var result = handler.handle(new VoteKarmaHandler.Command(
                commentId, voterId, KarmaVoteValue.DOWNVOTE));

        assertThat(result).isInstanceOf(VoteKarmaHandler.Result.Voted.class);
        verify(karmaVoteRepository).save(argThat(v -> v.getValue() == -1));
    }

    @Test
    void handle_reemplaza_upvote_por_downvote() {
        var authorId = UUID.randomUUID();
        var voterId = UUID.randomUUID();
        var commentId = UUID.randomUUID();
        var comment = buildComment(commentId, authorId);
        var voter = buildUser(voterId);

        var existingVote = new KarmaVoteEntity();
        existingVote.setValue(1);

        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(userRepository.findById(voterId)).thenReturn(Optional.of(voter));
        when(karmaVoteRepository.findByCommentAndVoter(comment, voter))
                .thenReturn(Optional.of(existingVote));

        var result = handler.handle(new VoteKarmaHandler.Command(
                commentId, voterId, KarmaVoteValue.DOWNVOTE));

        assertThat(result).isInstanceOf(VoteKarmaHandler.Result.Voted.class);
        assertThat(existingVote.getValue()).isEqualTo(-1);
    }

    @Test
    void handle_reemplaza_downvote_por_upvote() {
        var authorId = UUID.randomUUID();
        var voterId = UUID.randomUUID();
        var commentId = UUID.randomUUID();
        var comment = buildComment(commentId, authorId);
        var voter = buildUser(voterId);

        var existingVote = new KarmaVoteEntity();
        existingVote.setValue(-1);

        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(userRepository.findById(voterId)).thenReturn(Optional.of(voter));
        when(karmaVoteRepository.findByCommentAndVoter(comment, voter))
                .thenReturn(Optional.of(existingVote));

        var result = handler.handle(new VoteKarmaHandler.Command(
                commentId, voterId, KarmaVoteValue.UPVOTE));

        assertThat(result).isInstanceOf(VoteKarmaHandler.Result.Voted.class);
        assertThat(existingVote.getValue()).isEqualTo(1);
    }

    @Test
    void handle_remove_elimina_voto_existente() {
        var authorId = UUID.randomUUID();
        var voterId = UUID.randomUUID();
        var commentId = UUID.randomUUID();
        var comment = buildComment(commentId, authorId);
        var voter = buildUser(voterId);
        var existingVote = new KarmaVoteEntity();

        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(userRepository.findById(voterId)).thenReturn(Optional.of(voter));
        when(karmaVoteRepository.findByCommentAndVoter(comment, voter))
                .thenReturn(Optional.of(existingVote));

        var result = handler.handle(new VoteKarmaHandler.Command(
                commentId, voterId, KarmaVoteValue.REMOVE));

        assertThat(result).isInstanceOf(VoteKarmaHandler.Result.VoteRemoved.class);
        verify(karmaVoteRepository).delete(existingVote);
    }

    @Test
    void handle_remove_es_idempotente_cuando_no_existe_voto_previo() {
        var authorId = UUID.randomUUID();
        var voterId = UUID.randomUUID();
        var commentId = UUID.randomUUID();
        var comment = buildComment(commentId, authorId);
        var voter = buildUser(voterId);

        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(userRepository.findById(voterId)).thenReturn(Optional.of(voter));
        when(karmaVoteRepository.findByCommentAndVoter(comment, voter))
                .thenReturn(Optional.empty());

        var result = handler.handle(new VoteKarmaHandler.Command(
                commentId, voterId, KarmaVoteValue.REMOVE));

        assertThat(result).isInstanceOf(VoteKarmaHandler.Result.VoteRemoved.class);
        verify(karmaVoteRepository, never()).delete(any(KarmaVoteEntity.class));
    }
}
