# Data Model: Sistema de Comentarios con Karma

**Feature**: `001-comment-forum-karma`
**Date**: 2026-05-02

---

## Entidades nuevas

### CommentThreadEntity

**Tabla**: `comment_threads`
**Propósito**: Entidad intermedia que agrupa los comentarios de una entidad destino
(QUESTION o COURSE) sin FK directa.

| Campo | Tipo Java | Columna SQL | Restricciones |
|-------|-----------|-------------|---------------|
| `id` | `UUID` | `id UUID PK` | `@UuidGenerator` |
| `targetType` | `CommentTargetType` (enum) | `target_type VARCHAR(20) NOT NULL` | `@Enumerated(STRING)` |
| `targetId` | `UUID` | `target_id UUID NOT NULL` | sin FK |

**Restricciones de unicidad**: `UNIQUE (target_type, target_id)`

**Enum CommentTargetType**: `QUESTION`, `COURSE`

---

### CommentEntity

**Tabla**: `comments`
**Propósito**: Comentario individual dentro de un hilo. Puede ser raíz o respuesta.

| Campo | Tipo Java | Columna SQL | Restricciones |
|-------|-----------|-------------|---------------|
| `id` | `UUID` | `id UUID PK` | `@UuidGenerator` |
| `content` | `String` | `content VARCHAR(2000) NOT NULL` | no vacío |
| `author` | `UserEntity` | `author_id UUID NOT NULL` | `@ManyToOne LAZY`, FK → `users.id` |
| `authorDisplayName` | `String` | `author_display_name VARCHAR(255) NOT NULL` | snapshot al publicar |
| `thread` | `CommentThreadEntity` | `thread_id UUID NOT NULL` | `@ManyToOne LAZY`, FK → `comment_threads.id` |
| `parentComment` | `CommentEntity` (nullable) | `parent_comment_id UUID NULL` | `@ManyToOne LAZY`, FK → `comments.id`; `NULL` para comentarios raíz |
| `createdAt` | `LocalDateTime` | `created_at TIMESTAMP NOT NULL` | `updatable=false` |

**Índices**: `idx_comments_thread_id` en `thread_id`; `idx_comments_parent_id` en `parent_comment_id`

---

### KarmaVoteEntity

**Tabla**: `karma_votes`
**Propósito**: Registro de un voto de karma. Un registro por usuario+comentario.

| Campo | Tipo Java | Columna SQL | Restricciones |
|-------|-----------|-------------|---------------|
| `id` | `UUID` | `id UUID PK` | `@UuidGenerator` |
| `comment` | `CommentEntity` | `comment_id UUID NOT NULL` | `@ManyToOne LAZY`, FK → `comments.id` |
| `voter` | `UserEntity` | `voter_id UUID NOT NULL` | `@ManyToOne LAZY`, FK → `users.id` |
| `value` | `int` | `value SMALLINT NOT NULL` | CHECK `IN (-1, 1)` |

**Restricciones de unicidad**: `UNIQUE (comment_id, voter_id)`

---

## Entidades modificadas

### ErrorCode (enum en `models/`)

Nuevos valores a agregar:

| Código | HTTP Status | Mensaje |
|--------|-------------|---------|
| `COMMENT_NOT_FOUND` | 404 | `"Comment not found"` |
| `COMMENT_THREAD_NOT_FOUND` | 404 | `"Comment thread not found"` |
| `SELF_VOTE_NOT_ALLOWED` | 400 | `"Cannot vote on your own comment"` |
| `COMMENT_CONTENT_INVALID` | 400 | `"Comment content must be between 1 and 2000 characters"` |

---

## Repositorios nuevos

### CommentThreadRepository

```java
interface CommentThreadRepository extends JpaRepository<CommentThreadEntity, UUID> {
    Optional<CommentThreadEntity> findByTargetTypeAndTargetId(
        CommentTargetType targetType, UUID targetId);
}
```

### CommentRepository

```java
interface CommentRepository extends JpaRepository<CommentEntity, UUID> {

    // Comentarios raíz de un hilo, más recientes primero
    List<CommentEntity> findByThreadAndParentCommentIsNullOrderByCreatedAtDesc(
        CommentThreadEntity thread);

    // Respuestas directas de un comentario padre, más recientes primero
    List<CommentEntity> findByParentCommentOrderByCreatedAtDesc(
        CommentEntity parentComment);

    // Batch load de replies para N comentarios (usado en @BatchMapping)
    List<CommentEntity> findByParentCommentIdInOrderByCreatedAtDesc(
        Collection<UUID> parentCommentIds);
}
```

### KarmaVoteRepository

```java
interface KarmaVoteRepository extends JpaRepository<KarmaVoteEntity, UUID> {

    Optional<KarmaVoteEntity> findByCommentAndVoter(
        CommentEntity comment, UserEntity voter);

    // Karma total de un comentario
    @Query("SELECT COALESCE(SUM(kv.value), 0) FROM KarmaVoteEntity kv WHERE kv.comment.id = :commentId")
    int sumKarmaByCommentId(@Param("commentId") UUID commentId);

    // Upvotes y downvotes por separado
    @Query("SELECT COUNT(kv) FROM KarmaVoteEntity kv WHERE kv.comment.id = :commentId AND kv.value = 1")
    int countUpvotesByCommentId(@Param("commentId") UUID commentId);

    @Query("SELECT COUNT(kv) FROM KarmaVoteEntity kv WHERE kv.comment.id = :commentId AND kv.value = -1")
    int countDownvotesByCommentId(@Param("commentId") UUID commentId);

    // Para batch: voto del viewer para N comentarios
    @Query("SELECT kv FROM KarmaVoteEntity kv WHERE kv.comment.id IN :commentIds AND kv.voter.id = :voterId")
    List<KarmaVoteEntity> findByCommentIdsAndVoterId(
        @Param("commentIds") Collection<UUID> commentIds,
        @Param("voterId") UUID voterId);
}
```

---

## Handlers nuevos

### GetCommentsQuery

```java
public interface GetCommentsQuery {
    record Query(CommentTargetType targetType, UUID targetId) {}

    sealed interface Result {
        record Success(List<CommentEntity> comments) implements Result {}
        // ThreadNotFound no se expone: hilo vacío = lista vacía (ver spec US-1 escenario 2)
    }

    Result query(Query query);
}
```

### GetRepliesQuery

```java
public interface GetRepliesQuery {
    record Query(UUID parentCommentId) {}

    sealed interface Result {
        record Success(List<CommentEntity> replies) implements Result {}
        record CommentNotFound()                    implements Result {}
    }

    Result query(Query query);
}
```

### PostCommentHandler

```java
public interface PostCommentHandler {
    record Command(
        CommentTargetType targetType,  // null si es respuesta
        UUID targetId,                 // null si es respuesta
        UUID parentCommentId,          // null si es comentario raíz
        UUID authorId,
        String authorDisplayName,
        String content
    ) {}

    sealed interface Result {
        record Success(CommentEntity comment)  implements Result {}
        record ParentCommentNotFound()         implements Result {}
        record AuthorNotFound()                implements Result {}
        record ContentInvalid()                implements Result {}
    }

    Result handle(Command command);
}
```

### VoteKarmaHandler

```java
public interface VoteKarmaHandler {
    record Command(UUID commentId, UUID voterId, KarmaVoteValue value) {}

    sealed interface Result {
        record Voted(CommentEntity comment)        implements Result {}
        record VoteRemoved(CommentEntity comment)  implements Result {}
        record CommentNotFound()                   implements Result {}
        record VoterNotFound()                     implements Result {}
        record SelfVoteNotAllowed()                implements Result {}
    }

    Result handle(Command command);
}
```

---

## Migraciones Liquibase

Orden de creación (al final del master XML):

| Nº | Archivo | Responsabilidad |
|----|---------|-----------------|
| 010 | `010-create-comment-threads.sql` | Tabla `comment_threads` |
| 011 | `011-create-comments.sql` | Tabla `comments` con FKs |
| 012 | `012-create-karma-votes.sql` | Tabla `karma_votes` con unique constraint |
