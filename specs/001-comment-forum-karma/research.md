# Research: Sistema de Comentarios con Karma

**Feature**: `001-comment-forum-karma`
**Date**: 2026-05-02

## Decisión 1 — Asociación polimórfica sin FK (CommentThread)

**Decision**: `CommentThreadEntity` almacena `targetType` (enum `QUESTION | COURSE`) y
`targetId` (UUID). Sin `@ManyToOne` ni FK a la tabla destino. Restricción de unicidad
en `(target_type, target_id)`.

**Rationale**: La spec exige desacoplamiento; la tabla de comentarios no puede depender
de las tablas `questions` o `courses`. Este patrón permite extender el sistema a nuevas
entidades sin cambios de esquema. Consistente con el diseño de `target_id` + `target_type`
usado en sistemas de notificaciones y auditoría.

**Alternatives considered**:
- FK directa a `question_id` y `course_id` (nullable) — rechazada: viola la spec y
  dificulta extensión futura.
- Tabla separada por entidad (`question_comments`, `course_comments`) — rechazada:
  duplicación de esquema, viola Principio V.

---

## Decisión 2 — Autoreferencia en CommentEntity

**Decision**: `CommentEntity` tiene `@ManyToOne(fetch=FetchType.LAZY) CommentEntity parentComment`
con `@JoinColumn(name="parent_comment_id", nullable=true)`. Anidamiento sin límite de
profundidad. Las respuestas directas se cargan via `@BatchMapping` en el resolver.

**Rationale**: Autoreferencia JPA es el patrón estándar para árboles. `nullable=true`
diferencia comentarios raíz (parentComment == null) de respuestas. Spring Data JPA
maneja el JOIN correctamente.

**Alternatives considered**:
- Tabla separada `replies` — rechazada: duplicación innecesaria, misma estructura.
- Nested sets / materialized path — rechazada: complejidad injustificada para v1.

---

## Decisión 3 — Cálculo de karma on-the-fly

**Decision**: El karma se calcula via JPQL en `KarmaVoteRepository`:
`SELECT COALESCE(SUM(kv.value), 0) FROM KarmaVoteEntity kv WHERE kv.comment.id = :id`.
Upvotes y downvotes calculados con `COUNT` + condición `value = 1` / `value = -1`.
No se almacena una columna `karma` en `CommentEntity`.

**Rationale**: Consistencia garantizada (SC-003); sin riesgo de desincronización. El
volumen de votos por comentario en una plataforma de práctica es bajo; no se anticipa
carga que justifique desnormalización en v1.

**Alternatives considered**:
- Columna `karma INT` en `comments` actualizada en cada voto — rechazada: riesgo de
  race condition sin transacción explícita; mayor complejidad en `VoteKarmaHandlerImpl`.
- `@Formula` de Hibernate — rechazada: acopla la entidad al dialecto SQL, dificulta
  portabilidad con H2 en tests.

---

## Decisión 4 — Carga lazy de respuestas via @BatchMapping

**Decision**: `CommentResolver` expone `@BatchMapping` para el campo `replies` del
tipo `Comment`. Carga las respuestas directas de todos los comentarios en un batch
usando `CommentRepository.findByParentCommentIdInOrderByCreatedAtDesc(Set<UUID> ids)`.

**Rationale**: Evita N+1 queries al listar comentarios raíz. Mismo patrón documentado
como excepción para `QuestionResolver`. La spec (clarificación Q3) establece carga
lazy por nivel, lo que se modela exactamente con `@BatchMapping`.

**Alternatives considered**:
- `@OneToMany replies` en la entidad con `FetchType.EAGER` — rechazada: carga todo
  el árbol recursivamente, prohibido por la spec.
- `@OneToMany` lazy + `JOIN FETCH` en repositorio — rechazada: menos control sobre
  el batch, no compatible con paginación futura.

---

## Decisión 5 — Snapshot de authorDisplayName

**Decision**: Al crear un comentario, el handler acepta `authorDisplayName` (String) y
lo persiste en `CommentEntity.authorDisplayName` (`VARCHAR(255)`). El campo
`author` es `@ManyToOne UserEntity` (FK real a `users.id`). El nombre no se
actualiza si el usuario cambia su nombre después.

**Rationale**: Consistente con la clarificación Q5. `UserEntity` ya existe en el
proyecto (migración 005); tener FK real mantiene la integridad referencial del
`authorId`. El snapshot garantiza que el nombre visible en el comentario no cambia
retroactivamente (comportamiento estándar en sistemas de foro).

**Alternatives considered**:
- Solo `authorId` UUID sin FK ni snapshot — rechazada: la spec requiere mostrar un
  nombre legible (clarificación Q5).
- Resolver el nombre en runtime desde `UserEntity.name` — rechazada: el nombre del
  usuario puede cambiar; el comentario perdería su contexto histórico.

---

## Decisión 6 — KarmaVoteValue: enum con REMOVE

**Decision**: `KarmaVoteValue` es un enum con tres valores: `UPVOTE`, `DOWNVOTE`,
`REMOVE`. El handler `VoteKarmaHandler` interpreta `REMOVE` como eliminar el registro
existente de `KarmaVoteEntity`. Un `REMOVE` sin voto previo es idempotente (no error).

**Rationale**: Unificar el voto y su retiro en una sola mutation (`voteComment`)
simplifica el contrato GraphQL. La spec (US-4, escenario 3) requiere poder retirar
el voto; `REMOVE` es la forma más explícita y segura.

**Alternatives considered**:
- Mutation separada `removeKarmaVote` — rechazada: añade superficie de API sin ganar
  semántica; el cliente siempre conoce su estado de voto.
- Pasar `null` como valor — rechazada: los tipos non-null de GraphQL hacen que `null`
  sea ambiguo; `REMOVE` es más intencional.
