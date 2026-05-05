# Implementation Plan: Sistema de Comentarios con Karma

**Branch**: `001-comment-forum-karma` | **Date**: 2026-05-02 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `specs/001-comment-forum-karma/spec.md`

## Summary

Agregar un sistema de comentarios tipo foro con karma al `topic-practice-system`. Los
comentarios se asocian a preguntas o cursos mediante la entidad intermedia `CommentThread`
(sin FK directa), soportan anidamiento lazy por nivel, y tienen karma calculado a partir
de votos `KarmaVoteEntity` (un voto por usuario+comentario). Se añaden 2 queries, 2
mutations, 3 entidades JPA, 3 repositorios y 3 migraciones Liquibase.

## Technical Context

**Language/Version**: Java 25
**Primary Dependencies**: Spring Boot 4 · Spring GraphQL · Spring Data JPA
**Storage**: PostgreSQL (prod) · H2 `MODE=PostgreSQL` (test)
**Testing**: JUnit 5 · Mockito · ArchUnit 1.4.0 · Spring Boot Test
**Target Platform**: Linux server (Spring Boot embedded Tomcat)
**Project Type**: Web service — GraphQL API
**Performance Goals**: Tiempos de respuesta estándar de API web; karma calculado
on-the-fly via JPQL aggregate (no columna desnormalizada)
**Constraints**: Changesets Liquibase inmutables; migrations 010–012 se añaden al
final del master XML; sin cambios al stack ni nuevas dependencias externas
**Scale/Scope**: Mismo contexto que el proyecto existente; paginación de hilos fuera
de alcance en v1

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | ¿Pasa? | Evidencia |
|-----------|--------|-----------|
| I. Arquitectura por Capas | ✅ | `CommentResolver` → handlers → JPA; sin importaciones inversas |
| II. Handler Pattern | ✅ | 4 handlers con `Command/Query` record + `sealed Result` |
| III. GraphQL como Adaptador | ✅ | `CommentResolver` solo traslada args a Command y hace `switch` exhaustivo |
| IV. Disciplina de Tests | ✅ | Unit tests para handlers; `@SpringBootTest` para resolver |
| V. Simplicidad | ✅ | Sin abstracciones nuevas; karma calculado on-the-fly; patrones existentes reutilizados |

**Excepción documentada**: `CommentResolver` usa `KarmaVoteRepository` y
`CommentRepository` directamente en `@BatchMapping` (karma, upvotes, downvotes, replies).
Mismo patrón que `QuestionResolver` con `AnswerOptionRepository`. La regla ArchUnit
`resolvers → handlers` deberá deshabilitarse para este resolver (igual que la excepción
existente), o el acceso directo a repositorios desde `@BatchMapping` se excluye
explícitamente de la regla.

*Constitution Check post-diseño*: ✅ Sin violaciones adicionales detectadas en Fase 1.

## Project Structure

### Documentation (this feature)

```text
specs/001-comment-forum-karma/
├── plan.md              ← este archivo
├── research.md          ← Fase 0
├── data-model.md        ← Fase 1
├── quickstart.md        ← Fase 1
├── contracts/
│   └── graphql.md       ← Fase 1
└── tasks.md             ← generado por /speckit-tasks
```

### Source Code (repository root)

```text
src/main/java/dev/leocamacho/topicpractice/
├── graphql/
│   ├── resolvers/
│   │   └── CommentResolver.java              ← NUEVO
│   └── types/
│       ├── PostCommentInput.java             ← NUEVO
│       └── VoteCommentInput.java             ← NUEVO
├── handlers/
│   ├── commands/
│   │   ├── PostCommentHandler.java           ← NUEVO
│   │   ├── VoteKarmaHandler.java             ← NUEVO
│   │   └── impl/
│   │       ├── PostCommentHandlerImpl.java   ← NUEVO
│   │       └── VoteKarmaHandlerImpl.java     ← NUEVO
│   └── queries/
│       ├── GetCommentsQuery.java             ← NUEVO
│       ├── GetRepliesQuery.java              ← NUEVO
│       └── impl/
│           ├── GetCommentsQueryImpl.java     ← NUEVO
│           └── GetRepliesQueryImpl.java      ← NUEVO
├── jpa/
│   ├── entities/
│   │   ├── CommentThreadEntity.java          ← NUEVO
│   │   ├── CommentEntity.java                ← NUEVO
│   │   └── KarmaVoteEntity.java              ← NUEVO
│   └── repositories/
│       ├── CommentThreadRepository.java      ← NUEVO
│       ├── CommentRepository.java            ← NUEVO
│       └── KarmaVoteRepository.java          ← NUEVO
└── models/
    └── ErrorCode.java                        ← MODIFICADO (4 nuevos códigos)

src/main/resources/
├── graphql/
│   └── schema.graphqls                       ← MODIFICADO
└── db/changelog/
    ├── db.changelog-master.xml               ← MODIFICADO (3 entradas nuevas)
    ├── 010-create-comment-threads.sql        ← NUEVO
    ├── 011-create-comments.sql               ← NUEVO
    └── 012-create-karma-votes.sql            ← NUEVO

src/test/java/dev/leocamacho/topicpractice/
├── handlers/commands/impl/
│   ├── PostCommentHandlerImplTest.java       ← NUEVO
│   └── VoteKarmaHandlerImplTest.java         ← NUEVO
└── graphql/resolvers/
    └── CommentResolverTest.java              ← NUEVO
```

**Structure Decision**: Single project; código en el proyecto Spring Boot existente.
No se crea ningún módulo ni proyecto adicional.

## Complexity Tracking

| Violación | Por qué es necesaria | Alternativa rechazada porque |
|-----------|----------------------|------------------------------|
| `CommentResolver` accede a `KarmaVoteRepository` y `CommentRepository` en `@BatchMapping` | El cálculo de karma y la carga de replies requieren acceso a repositorios; mover esto a handlers añadiría handlers solo para agregaciones N+1 sin caso de uso real | Un handler `GetKarmaForCommentsBatchQuery` sería una abstracción prematura sin valor semántico propio |
