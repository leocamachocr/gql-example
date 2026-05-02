---
description: "Task list for Sistema de Comentarios con Karma"
---

# Tasks: Sistema de Comentarios con Karma

**Input**: Design documents from `specs/001-comment-forum-karma/`
**Prerequisites**: plan.md ✅ · spec.md ✅ · research.md ✅ · data-model.md ✅ · contracts/graphql.md ✅

**Tests**: Incluidos — mandatorios por Principio IV de la constitución (unit tests para
handlers, `@SpringBootTest` para resolver).

**Organization**: Tareas agrupadas por historia de usuario para habilitar implementación
y verificación independiente de cada historia.

## Format: `[ID] [P?] [Story?] Description`

- **[P]**: Se puede ejecutar en paralelo (archivos distintos, sin dependencias incompletas)
- **[Story]**: Historia de usuario a la que pertenece (US1–US4)
- Cada tarea incluye el path exacto del archivo

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Tipos de dominio compartidos necesarios antes de cualquier historia.

- [ ] T001 [P] Add COMMENT_NOT_FOUND, COMMENT_THREAD_NOT_FOUND, SELF_VOTE_NOT_ALLOWED, COMMENT_CONTENT_INVALID to `src/main/java/dev/leocamacho/topicpractice/models/ErrorCode.java`
- [ ] T002 [P] Create `CommentTargetType` enum (QUESTION, COURSE) in `src/main/java/dev/leocamacho/topicpractice/models/CommentTargetType.java`
- [ ] T003 [P] Create `KarmaVoteValue` enum (UPVOTE, DOWNVOTE, REMOVE) in `src/main/java/dev/leocamacho/topicpractice/models/KarmaVoteValue.java`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Migraciones Liquibase, entidades JPA, repositorios e input types. DEBEN completarse antes de cualquier historia de usuario.

**⚠️ CRITICAL**: Ninguna historia puede comenzar hasta completar esta fase.

**Migraciones** (deben crearse en orden por restricciones FK):

- [ ] T004 Create `src/main/resources/db/changelog/010-create-comment-threads.sql` — tabla `comment_threads (id UUID PK, target_type VARCHAR(20) NOT NULL, target_id UUID NOT NULL, UNIQUE(target_type, target_id))`
- [ ] T005 Register changeset 010 at the end of `src/main/resources/db/changelog/db.changelog-master.xml` with `author="lcamacho"`
- [ ] T006 Create `src/main/resources/db/changelog/011-create-comments.sql` — tabla `comments (id, content VARCHAR(2000) NOT NULL, author_id UUID NOT NULL FK→users.id, author_display_name VARCHAR(255) NOT NULL, thread_id UUID NOT NULL FK→comment_threads.id, parent_comment_id UUID NULL FK→comments.id, created_at TIMESTAMP NOT NULL)` con índices en `thread_id` y `parent_comment_id`
- [ ] T007 Register changeset 011 at the end of `src/main/resources/db/changelog/db.changelog-master.xml`
- [ ] T008 Create `src/main/resources/db/changelog/012-create-karma-votes.sql` — tabla `karma_votes (id, comment_id UUID NOT NULL FK→comments.id, voter_id UUID NOT NULL FK→users.id, value SMALLINT NOT NULL CHECK(value IN (-1,1)), UNIQUE(comment_id, voter_id))`
- [ ] T009 Register changeset 012 at the end of `src/main/resources/db/changelog/db.changelog-master.xml`

**Entidades JPA** (pueden crearse en paralelo; requieren T004–T009 para tests):

- [ ] T010 [P] Create `CommentThreadEntity` (@Entity, @Table("comment_threads"), @UuidGenerator id, @Enumerated(STRING) targetType, UUID targetId, @Column unique constraint via @Table uniqueConstraints) in `src/main/java/dev/leocamacho/topicpractice/jpa/entities/CommentThreadEntity.java`
- [ ] T011 [P] Create `CommentEntity` (@Entity, @Table("comments"), @UuidGenerator id, content VARCHAR(2000), @ManyToOne(LAZY) UserEntity author, authorDisplayName, @ManyToOne(LAZY) CommentThreadEntity thread, @ManyToOne(LAZY, nullable) CommentEntity parentComment, LocalDateTime createdAt) in `src/main/java/dev/leocamacho/topicpractice/jpa/entities/CommentEntity.java`
- [ ] T012 [P] Create `KarmaVoteEntity` (@Entity, @Table("karma_votes"), @UuidGenerator id, @ManyToOne(LAZY) CommentEntity comment, @ManyToOne(LAZY) UserEntity voter, int value) in `src/main/java/dev/leocamacho/topicpractice/jpa/entities/KarmaVoteEntity.java`

**Repositorios** (pueden crearse en paralelo):

- [ ] T013 [P] Create `CommentThreadRepository` with `findByTargetTypeAndTargetId(CommentTargetType, UUID): Optional<CommentThreadEntity>` in `src/main/java/dev/leocamacho/topicpractice/jpa/repositories/CommentThreadRepository.java`
- [ ] T014 [P] Create `CommentRepository` with `findByThreadAndParentCommentIsNullOrderByCreatedAtDesc`, `findByParentCommentOrderByCreatedAtDesc`, `findByParentCommentIdInOrderByCreatedAtDesc(Collection<UUID>)` in `src/main/java/dev/leocamacho/topicpractice/jpa/repositories/CommentRepository.java`
- [ ] T015 [P] Create `KarmaVoteRepository` with `findByCommentAndVoter`, JPQL queries `sumKarmaByCommentId`, `countUpvotesByCommentId`, `countDownvotesByCommentId`, `findByCommentIdsAndVoterId` in `src/main/java/dev/leocamacho/topicpractice/jpa/repositories/KarmaVoteRepository.java`

**Input types y schema GraphQL** (pueden crearse en paralelo):

- [ ] T016 [P] Create `PostCommentInput` record (targetType, targetId, parentCommentId, authorId, authorDisplayName, content) in `src/main/java/dev/leocamacho/topicpractice/graphql/types/PostCommentInput.java`
- [ ] T017 [P] Create `VoteCommentInput` record (commentId, voterId, value) in `src/main/java/dev/leocamacho/topicpractice/graphql/types/VoteCommentInput.java`
- [ ] T018 [P] Add `Comment` type, `CommentTargetType` enum, `KarmaVoteValue` enum, `PostCommentInput` input and `VoteCommentInput` input to `src/main/resources/graphql/schema.graphqls` (no añadir aún las operaciones Query/Mutation — se agregan por historia)

**Checkpoint**: Fundación lista — las historias de usuario pueden comenzar.

---

## Phase 3: User Story 1 - Ver hilo de comentarios (Priority: P1) 🎯 MVP

**Goal**: Un usuario puede consultar los comentarios raíz de una pregunta o curso con sus
respuestas directas (un nivel), karma y datos del autor — sin autenticación.

**Independent Test**: Ejecutar `getComments(targetType: COURSE, targetId: <id>)` contra
la instancia local y verificar que devuelve comentarios con `replies`, `karma`, `upvotes`,
`downvotes` y `authorDisplayName` correctos.

### Implementation for User Story 1

- [ ] T019 [P] [US1] Create `GetCommentsQuery` interface with `record Query(CommentTargetType targetType, UUID targetId)` and `sealed interface Result { record Success(List<CommentEntity> comments) implements Result; }` in `src/main/java/dev/leocamacho/topicpractice/handlers/queries/GetCommentsQuery.java`
- [ ] T020 [P] [US1] Create `GetRepliesQuery` interface with `record Query(UUID parentCommentId)` and `sealed interface Result { record Success; record CommentNotFound; }` in `src/main/java/dev/leocamacho/topicpractice/handlers/queries/GetRepliesQuery.java`
- [ ] T021 [P] [US1] Create `GetCommentsQueryImpl` — finds or returns empty list when thread absent; loads root comments via `findByThreadAndParentCommentIsNullOrderByCreatedAtDesc` in `src/main/java/dev/leocamacho/topicpractice/handlers/queries/impl/GetCommentsQueryImpl.java`
- [ ] T022 [P] [US1] Create `GetRepliesQueryImpl` — loads `CommentEntity` by id, returns `CommentNotFound` if absent, else `findByParentCommentOrderByCreatedAtDesc` in `src/main/java/dev/leocamacho/topicpractice/handlers/queries/impl/GetRepliesQueryImpl.java`
- [ ] T023 [US1] Create `CommentResolver` with `@QueryMapping getComments` (switch on GetCommentsQuery.Result) and `@QueryMapping getReplies` (switch on GetRepliesQuery.Result, throws COMMENT_NOT_FOUND on miss) in `src/main/java/dev/leocamacho/topicpractice/graphql/resolvers/CommentResolver.java`
- [ ] T024 [US1] Add `@BatchMapping replies(List<CommentEntity> comments): Map<CommentEntity, List<CommentEntity>>` using `CommentRepository.findByParentCommentIdInOrderByCreatedAtDesc` to `src/main/java/dev/leocamacho/topicpractice/graphql/resolvers/CommentResolver.java`
- [ ] T025 [US1] Add `@BatchMapping karma`, `@BatchMapping upvotes`, `@BatchMapping downvotes` using `KarmaVoteRepository` aggregate queries to `src/main/java/dev/leocamacho/topicpractice/graphql/resolvers/CommentResolver.java`
- [ ] T026 [P] [US1] Add `getComments(targetType: CommentTargetType!, targetId: ID!): [Comment!]!` and `getReplies(parentCommentId: ID!): [Comment!]!` to `Query` type in `src/main/resources/graphql/schema.graphqls`
- [ ] T027 [P] [US1] Unit test for `GetCommentsQueryImpl` (hilo con comentarios, hilo vacío, hilo inexistente devuelve lista vacía) in `src/test/java/dev/leocamacho/topicpractice/handlers/queries/impl/GetCommentsQueryImplTest.java`
- [ ] T028 [P] [US1] Unit test for `GetRepliesQueryImpl` (replies existentes, padre inexistente devuelve CommentNotFound) in `src/test/java/dev/leocamacho/topicpractice/handlers/queries/impl/GetRepliesQueryImplTest.java`
- [ ] T029 [US1] Spring Boot test for `getComments` and `getReplies` using `ExecutionGraphQlServiceTester` with `@MockitoBean` for handlers in `src/test/java/dev/leocamacho/topicpractice/graphql/resolvers/CommentResolverTest.java`

**Checkpoint**: US1 completamente funcional y verificable de forma independiente.

---

## Phase 4: User Story 2 - Publicar comentario en un hilo (Priority: P2)

**Goal**: Un usuario autenticado puede publicar un comentario raíz en el hilo de una pregunta
o curso; el hilo se crea automáticamente si no existe.

**Independent Test**: Ejecutar `postComment` con `targetType: QUESTION` y `targetId` válido,
luego `getComments` para verificar que el comentario aparece con karma = 0.

### Implementation for User Story 2

- [ ] T030 [P] [US2] Create `PostCommentHandler` interface with full `Command` record (targetType, targetId, parentCommentId, authorId, authorDisplayName, content) and `sealed interface Result { Success, ParentCommentNotFound, AuthorNotFound, ContentInvalid }` in `src/main/java/dev/leocamacho/topicpractice/handlers/commands/PostCommentHandler.java`
- [ ] T031 [US2] Create `PostCommentHandlerImpl` implementing both paths — root comment (find/create thread via CommentThreadRepository, load UserEntity, validate content, save CommentEntity) and reply (load parent CommentEntity, load UserEntity, validate content, save CommentEntity with parentComment set) in `src/main/java/dev/leocamacho/topicpractice/handlers/commands/impl/PostCommentHandlerImpl.java`
- [ ] T032 [US2] Add `@MutationMapping postComment` with exhaustive switch on `PostCommentHandler.Result` to `src/main/java/dev/leocamacho/topicpractice/graphql/resolvers/CommentResolver.java`
- [ ] T033 [P] [US2] Add `postComment(input: PostCommentInput!): Comment!` to `Mutation` type in `src/main/resources/graphql/schema.graphqls`
- [ ] T034 [P] [US2] Unit test for `PostCommentHandlerImpl` root comment path (hilo nuevo creado, hilo existente reutilizado, autor inexistente, contenido inválido) in `src/test/java/dev/leocamacho/topicpractice/handlers/commands/impl/PostCommentHandlerImplTest.java`

**Checkpoint**: US2 completo — `postComment` de comentario raíz funcional.

---

## Phase 5: User Story 3 - Responder a un comentario (Priority: P3)

**Goal**: Un usuario autenticado puede responder a un comentario existente; la respuesta
aparece como reply directo bajo ese comentario.

**Independent Test**: Ejecutar `postComment` con `parentCommentId` válido y luego
`getComments` para verificar que la respuesta aparece en `replies` del comentario padre.

### Implementation for User Story 3

- [ ] T035 [P] [US3] Unit test for `PostCommentHandlerImpl` reply path (reply a comentario existente, padre inexistente devuelve ParentCommentNotFound) in `src/test/java/dev/leocamacho/topicpractice/handlers/commands/impl/PostCommentHandlerImplTest.java`
- [ ] T036 [P] [US3] Unit test for `PostCommentHandlerImpl` reply de segundo nivel (reply a un reply) in `src/test/java/dev/leocamacho/topicpractice/handlers/commands/impl/PostCommentHandlerImplTest.java`
- [ ] T037 [US3] Spring Boot test for `postComment` mutation (comentario raíz + reply directo + reply de reply) in `src/test/java/dev/leocamacho/topicpractice/graphql/resolvers/CommentResolverTest.java`

**Checkpoint**: US2 + US3 independientemente verificables — posting y threading funcional.

---

## Phase 6: User Story 4 - Votar karma en un comentario (Priority: P4)

**Goal**: Un usuario autenticado puede emitir, reemplazar o retirar su voto de karma en
cualquier comentario que no sea propio. El karma se refleja inmediatamente.

**Independent Test**: Ejecutar `voteComment` UPVOTE, verificar karma = 1; luego DOWNVOTE,
verificar karma = -1; luego REMOVE, verificar karma = 0. Intentar votar propio comentario
y verificar error SELF_VOTE_NOT_ALLOWED.

### Implementation for User Story 4

- [ ] T038 [P] [US4] Create `VoteKarmaHandler` interface with `record Command(UUID commentId, UUID voterId, KarmaVoteValue value)` and `sealed interface Result { Voted(CommentEntity), VoteRemoved(CommentEntity), CommentNotFound, VoterNotFound, SelfVoteNotAllowed }` in `src/main/java/dev/leocamacho/topicpractice/handlers/commands/VoteKarmaHandler.java`
- [ ] T039 [US4] Create `VoteKarmaHandlerImpl` — load comment+voter, guard self-vote, for UPVOTE/DOWNVOTE upsert KarmaVoteEntity via `findByCommentAndVoter`, for REMOVE delete if present (idempotent) in `src/main/java/dev/leocamacho/topicpractice/handlers/commands/impl/VoteKarmaHandlerImpl.java`
- [ ] T040 [US4] Add `@MutationMapping voteComment` with exhaustive switch on `VoteKarmaHandler.Result` (Voted → comment, VoteRemoved → comment, errors → BaseException) to `src/main/java/dev/leocamacho/topicpractice/graphql/resolvers/CommentResolver.java`
- [ ] T041 [P] [US4] Add `voteComment(input: VoteCommentInput!): Comment!` to `Mutation` type in `src/main/resources/graphql/schema.graphqls`
- [ ] T042 [P] [US4] Unit test for `VoteKarmaHandlerImpl` covering: primer upvote, primer downvote, reemplazar upvote→downvote, reemplazar downvote→upvote, REMOVE con voto previo, REMOVE sin voto previo (idempotente), self-vote guard, comment not found, voter not found in `src/test/java/dev/leocamacho/topicpractice/handlers/commands/impl/VoteKarmaHandlerImplTest.java`
- [ ] T043 [US4] Spring Boot test for `voteComment` mutation (upvote, replace, remove, self-vote error) in `src/test/java/dev/leocamacho/topicpractice/graphql/resolvers/CommentResolverTest.java`

**Checkpoint**: Todas las historias de usuario son independientemente funcionales y verificables.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Validación final, documentación y datos de prueba locales.

- [ ] T044 Run `./gradlew test` and resolve all failures and compilation warnings
- [ ] T045 Document `CommentResolver` `@BatchMapping` ArchUnit exception in `CLAUDE.md` under "Excepción documentada" (same pattern as `QuestionResolver` + `AnswerOptionRepository`)
- [ ] T046 [P] Add sample comments seed to `src/main/java/dev/leocamacho/topicpractice/init/DataInitializer.java` for local profile (one thread per course, 2–3 comments with 1 reply each)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Sin dependencias — puede iniciar inmediatamente.
- **Foundational (Phase 2)**: Depende de Phase 1 (usa ErrorCode, CommentTargetType, KarmaVoteValue).
  **BLOQUEA todas las historias de usuario**.
- **US1 (Phase 3)**: Depende de Phase 2 (usa entidades y repositorios). Sin dependencia en US2/US3/US4.
- **US2 (Phase 4)**: Depende de Phase 2. Sin dependencia en US1/US3/US4 (solo añade PostCommentHandler y extiende CommentResolver).
- **US3 (Phase 5)**: Depende de Phase 4 (PostCommentHandlerImpl ya implementado). Solo tests adicionales.
- **US4 (Phase 6)**: Depende de Phase 2. Sin dependencia en US1/US2/US3 (handler independiente).
- **Polish (Phase 7)**: Depende de completar todas las historias deseadas.

### User Story Dependencies

- **US1 (P1)**: Puede iniciar después de Phase 2 — sin dependencias entre historias.
- **US2 (P2)**: Puede iniciar después de Phase 2 — sin dependencias entre historias.
- **US3 (P3)**: Depende de US2 (PostCommentHandlerImpl ya debe existir).
- **US4 (P4)**: Puede iniciar después de Phase 2 — sin dependencias entre historias.

### Within Each User Story

- Interfaces de handler → implementaciones → resolver → schema
- Tests unitarios pueden escribirse en paralelo con la implementación (archivos distintos)
- Tests Spring Boot al finalizar la implementación del resolver

### Parallel Opportunities

- T001, T002, T003 — en paralelo (archivos distintos)
- T010, T011, T012 — en paralelo (entidades distintas)
- T013, T014, T015 — en paralelo (repositorios distintos)
- T016, T017, T018 — en paralelo
- T019, T020 — en paralelo (interfaces distintas)
- T021, T022 — en paralelo (impls distintas, una vez T019/T020 listos)
- T027, T028 — en paralelo (tests de distintas clases)
- US2 (T030–T034) y US4 (T038–T043) pueden ejecutarse en paralelo (handlers distintos, no comparten archivos excepto schema.graphqls y CommentResolver.java — coordinar esos 2 archivos)

---

## Parallel Example: Phase 2

```
# Batch 1 — Migrations (secuenciales por FK):
T004 → T005 → T006 → T007 → T008 → T009

# Batch 2 — Entidades, repositorios e inputs (paralelos entre sí, después de T004+):
T010 · T011 · T012 · T013 · T014 · T015 · T016 · T017 · T018
```

## Parallel Example: US1

```
# Batch 1 — Interfaces (paralelas):
T019 · T020

# Batch 2 — Implementaciones (paralelas, dependen de batch 1):
T021 · T022

# Batch 3 — Resolver (secuencial, depende de T021+T022):
T023 → T024 → T025

# Batch 3b — Schema + Tests (paralelos con resolver):
T026 · T027 · T028

# Batch 4 — Spring Boot test (depende de T023+):
T029
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup (T001–T003)
2. Complete Phase 2: Foundational (T004–T018) — CRÍTICO
3. Complete Phase 3: User Story 1 (T019–T029)
4. **STOP and VALIDATE**: `getComments` y `getReplies` funcionan en GraphiQL con datos reales
5. Demostrar a stakeholders si aplica

### Incremental Delivery

1. Setup + Foundational → Base lista
2. +US1 → Lectura de comentarios funcional (MVP)
3. +US2 → Publicación de comentarios
4. +US3 → Verificación del threading (misma impl, más tests)
5. +US4 → Sistema de karma completo
6. Polish → Tests pasan, documentación actualizada

### Parallel Team Strategy

Con múltiples desarrolladores después de Phase 2:
- Dev A: US1 (GetCommentsQuery, GetRepliesQuery, @QueryMapping + @BatchMapping)
- Dev B: US2 + US3 (PostCommentHandler, @MutationMapping)
- Dev C: US4 (VoteKarmaHandler, @MutationMapping)

---

## Notes

- [P] = archivos distintos sin dependencias incompletas
- [Story] mapea cada tarea a su historia de usuario
- Las migraciones 010–012 deben crearse en orden (FK constraints)
- Tests de handler con `@ExtendWith(MockitoExtension.class)` — sin Spring context
- Tests de resolver con `@SpringBootTest(webEnvironment=NONE)` + `ExecutionGraphQlServiceTester`
- El karma se calcula via JPQL on-the-fly; no hay columna `karma` en `comments`
- `REMOVE` sin voto previo es idempotente — no lanzar error
- Validar que `./gradlew test` pasa antes de marcar cualquier historia como completada
