# GraphQL Contract: Sistema de Comentarios con Karma

**Feature**: `001-comment-forum-karma`
**Date**: 2026-05-02
**File to modify**: `src/main/resources/graphql/schema.graphqls`

---

## Nuevos enums

```graphql
enum CommentTargetType {
  QUESTION
  COURSE
}

enum KarmaVoteValue {
  UPVOTE
  DOWNVOTE
  REMOVE
}
```

---

## Nuevos tipos

```graphql
type Comment {
  id: ID!
  content: String!
  authorId: ID!
  authorDisplayName: String!
  createdAt: String!
  karma: Int!
  upvotes: Int!
  downvotes: Int!
  replies: [Comment!]!
}
```

**Notas de diseño:**

- `karma` = suma de todos los votos vigentes (puede ser negativo).
- `replies` = solo las respuestas directas (un nivel); subárboles más profundos se
  obtienen con `getReplies(parentCommentId)`.
- `viewerVote` se omite en v1; el cliente puede inferir el estado de voto desde la
  mutation `voteComment` o usando `getReplies` con el voterId. Se puede agregar como
  campo opcional en una iteración futura con un argumento `viewerId: ID`.

---

## Nuevos inputs

```graphql
input PostCommentInput {
  # Requerido para comentario raíz (mutuamente excluyente con parentCommentId)
  targetType: CommentTargetType
  targetId: ID
  # Requerido para respuesta (mutuamente excluyente con targetType/targetId)
  parentCommentId: ID
  # Siempre requeridos
  authorId: ID!
  authorDisplayName: String!
  content: String!
}

input VoteCommentInput {
  commentId: ID!
  voterId: ID!
  value: KarmaVoteValue!
}
```

**Validaciones aplicadas en el handler** (no en GraphQL schema):
- `content` no vacío y ≤ 2 000 caracteres.
- `PostCommentInput`: exactamente uno de (`targetType`+`targetId`) o `parentCommentId`
  debe estar presente; si ambos o ninguno → `ContentInvalid`.
- `VoteCommentInput` con `value = REMOVE` y sin voto previo → idempotente, éxito sin error.

---

## Modificaciones al tipo Query

```graphql
# Añadir a la sección type Query { ... }:

getComments(targetType: CommentTargetType!, targetId: ID!): [Comment!]!
getReplies(parentCommentId: ID!): [Comment!]!
```

---

## Modificaciones al tipo Mutation

```graphql
# Añadir a la sección type Mutation { ... }:

postComment(input: PostCommentInput!): Comment!
voteComment(input: VoteCommentInput!): Comment!
```

---

## Comportamiento de errores GraphQL

Los siguientes `ErrorCode` se traducen a extensiones GraphQL por `GraphQlExceptionHandler`:

| ErrorCode | HTTP | Cuándo ocurre |
|-----------|------|----------------|
| `COMMENT_NOT_FOUND` | 404 | `getReplies` con `parentCommentId` inexistente; `voteComment` con `commentId` inexistente |
| `SELF_VOTE_NOT_ALLOWED` | 400 | `voteComment` cuando `voterId == comment.authorId` |
| `COMMENT_CONTENT_INVALID` | 400 | `postComment` con contenido vacío o > 2 000 chars |
| `USER_NOT_FOUND` (existente) | 404 | `postComment` o `voteComment` con `authorId`/`voterId` inexistente |

---

## Ejemplos de queries (para GraphiQL)

### Leer comentarios de una pregunta

```graphql
query {
  getComments(targetType: QUESTION, targetId: "REPLACE_UUID") {
    id
    content
    authorDisplayName
    createdAt
    karma
    upvotes
    downvotes
    replies {
      id
      content
      authorDisplayName
      karma
    }
  }
}
```

### Publicar comentario raíz

```graphql
mutation {
  postComment(input: {
    targetType: QUESTION
    targetId: "REPLACE_UUID"
    authorId: "REPLACE_UUID"
    authorDisplayName: "Juan Pérez"
    content: "Excelente pregunta sobre IAM."
  }) {
    id
    content
    karma
  }
}
```

### Responder a un comentario

```graphql
mutation {
  postComment(input: {
    parentCommentId: "REPLACE_UUID"
    authorId: "REPLACE_UUID"
    authorDisplayName: "María García"
    content: "Totalmente de acuerdo."
  }) {
    id
    content
    replies { id }
  }
}
```

### Votar karma

```graphql
mutation {
  voteComment(input: {
    commentId: "REPLACE_UUID"
    voterId: "REPLACE_UUID"
    value: UPVOTE
  }) {
    id
    karma
    upvotes
    downvotes
  }
}
```

### Retirar voto

```graphql
mutation {
  voteComment(input: {
    commentId: "REPLACE_UUID"
    voterId: "REPLACE_UUID"
    value: REMOVE
  }) {
    id
    karma
  }
}
```

### Cargar respuestas del segundo nivel

```graphql
query {
  getReplies(parentCommentId: "REPLACE_UUID") {
    id
    content
    authorDisplayName
    karma
    replies {
      id
      content
    }
  }
}
```
