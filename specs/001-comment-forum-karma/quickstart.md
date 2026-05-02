# Quickstart: Sistema de Comentarios con Karma

**Feature**: `001-comment-forum-karma`
**Date**: 2026-05-02

## Prerrequisitos

```bash
# PostgreSQL corriendo en local
docker compose up -d

# Arrancar con perfil local (carga DataInitializer con datos de prueba)
./gradlew bootRun --args='--spring.profiles.active=local'

# Abrir GraphiQL
# http://localhost:8080/graphiql
```

## Flujo de verificación mínimo

### 1. Obtener IDs de datos existentes

```graphql
query {
  getCourses { id name }
}
```

```graphql
query {
  getTopicsByCourse(courseId: "REPLACE_COURSE_ID") {
    id
    name
  }
}
```

Toma un `courseId` y un `questionId` (via `getQuestionsByTopic`) para los pasos siguientes.

---

### 2. Publicar el primer comentario en un curso

```graphql
mutation {
  postComment(input: {
    targetType: COURSE
    targetId: "REPLACE_COURSE_ID"
    authorId: "REPLACE_USER_ID"
    authorDisplayName: "Ana López"
    content: "Este curso es muy completo."
  }) {
    id
    content
    karma
    upvotes
    downvotes
  }
}
```

**Esperado**: karma = 0, upvotes = 0, downvotes = 0.

---

### 3. Leer el hilo del curso

```graphql
query {
  getComments(targetType: COURSE, targetId: "REPLACE_COURSE_ID") {
    id
    content
    authorDisplayName
    karma
    replies { id }
  }
}
```

**Esperado**: lista con el comentario creado en el paso 2; `replies` vacío.

---

### 4. Responder al comentario

```graphql
mutation {
  postComment(input: {
    parentCommentId: "COMMENT_ID_DEL_PASO_2"
    authorId: "REPLACE_ANOTHER_USER_ID"
    authorDisplayName: "Pedro Ruiz"
    content: "Concuerdo, especialmente el módulo de JPA."
  }) {
    id
    content
    karma
  }
}
```

---

### 5. Verificar que la respuesta aparece como reply

```graphql
query {
  getComments(targetType: COURSE, targetId: "REPLACE_COURSE_ID") {
    id
    content
    replies {
      id
      content
      authorDisplayName
    }
  }
}
```

**Esperado**: el comentario del paso 2 tiene un reply con el contenido del paso 4.

---

### 6. Votar karma positivo

```graphql
mutation {
  voteComment(input: {
    commentId: "COMMENT_ID_DEL_PASO_2"
    voterId: "REPLACE_ANOTHER_USER_ID"
    value: UPVOTE
  }) {
    id
    karma
    upvotes
    downvotes
  }
}
```

**Esperado**: karma = 1, upvotes = 1, downvotes = 0.

---

### 7. Cambiar voto a negativo

```graphql
mutation {
  voteComment(input: {
    commentId: "COMMENT_ID_DEL_PASO_2"
    voterId: "REPLACE_ANOTHER_USER_ID"
    value: DOWNVOTE
  }) {
    id
    karma
    upvotes
    downvotes
  }
}
```

**Esperado**: karma = -1, upvotes = 0, downvotes = 1.

---

### 8. Retirar el voto

```graphql
mutation {
  voteComment(input: {
    commentId: "COMMENT_ID_DEL_PASO_2"
    voterId: "REPLACE_ANOTHER_USER_ID"
    value: REMOVE
  }) {
    id
    karma
    upvotes
    downvotes
  }
}
```

**Esperado**: karma = 0, upvotes = 0, downvotes = 0.

---

### 9. Intentar votar el propio comentario (error esperado)

```graphql
mutation {
  voteComment(input: {
    commentId: "COMMENT_ID_DEL_PASO_2"
    voterId: "REPLACE_USER_ID"   # mismo userId que creó el comentario
    value: UPVOTE
  }) {
    id
    karma
  }
}
```

**Esperado**: error GraphQL con `code: "SELF_VOTE_NOT_ALLOWED"`.

---

### 10. Ejecutar tests automatizados

```bash
# Todos los tests (H2 en memoria, sin PostgreSQL)
./gradlew test

# Sin warnings de compilación
./gradlew build -x test
```

**Esperado**: BUILD SUCCESSFUL, sin errores ni warnings.
