# GraphQL Contract Checklist: Sistema de Comentarios con Karma

**Purpose**: Validate GraphQL contract completeness, clarity and consistency between spec, contracts/graphql.md and schema.graphqls — for PR gate and spec review
**Created**: 2026-05-04
**Feature**: [spec.md](../spec.md) · [contracts/graphql.md](../contracts/graphql.md)
**Scope**: Phases 3–7 (US1–US4 + Polish)

---

## Requirement Completeness

- [ ] CHK001 - ¿Están documentados en el contrato los campos que `postComment` y `voteComment` devuelven sobre el `Comment` recién modificado (especialmente `replies`, `upvotes`, `downvotes`)? [Completeness, Contracts §Mutaciones]
- [ ] CHK002 - ¿El error `COMMENT_THREAD_NOT_FOUND` definido en `ErrorCode` (T001) tiene al menos un caso de uso documentado en la tabla de errores del contrato? [Completeness, Gap, Contracts §Errores]
- [ ] CHK003 - ¿El contrato especifica el estado inicial del campo `replies` cuando se devuelve un `Comment` recién creado (lista vacía `[]` vs. potencialmente nulo)? [Completeness, Gap, Contracts §Tipos]
- [ ] CHK004 - ¿Están los requisitos de la historia US1 completos respecto al campo `viewerVote` de FR-011? El contrato omite el campo con una nota de diseño, pero la spec no lo marca explícitamente como diferido. [Completeness, Conflict, Spec §FR-011 vs Contracts §Tipos]
- [ ] CHK005 - ¿El contrato documenta qué devuelve `getComments` cuando la combinación `targetType`+`targetId` no existe (lista vacía vs. error)? FR-003 dice que el hilo se crea al publicar, no al leer. [Completeness, Spec §FR-001 vs FR-003]

---

## Requirement Clarity

- [ ] CHK006 - ¿`createdAt: String!` en el tipo `Comment` especifica el formato de serialización (ISO 8601, epoch millis, timezone UTC) para que los clientes puedan parsearlo sin ambigüedad? [Clarity, Contracts §Tipos]
- [ ] CHK007 - ¿La semántica de `KarmaVoteValue.REMOVE` está documentada explícitamente como una acción de retiro (no un estado almacenable), para que no se confunda con un tercer tipo de voto? [Clarity, Contracts §Enums]
- [ ] CHK008 - ¿La invariante de exclusión mutua entre (`targetType`+`targetId`) y `parentCommentId` en `PostCommentInput` está expresada con suficiente claridad para que sea implementable y testeable sin conocimiento implícito? [Clarity, Contracts §Inputs]
- [ ] CHK009 - ¿El término "usuario autenticado" en US2, US3 y US4 está cuantificado con un mecanismo concreto de integración en el contrato, o se delega completamente al sistema existente sin documentación de frontera? [Clarity, Assumption, Spec §Assumptions]
- [ ] CHK010 - ¿El contrato aclara si `karma` puede devolver valores negativos sin límite inferior, y si el tipo `Int!` es suficiente para el rango esperado? [Clarity, Spec §FR-010, Contracts §Tipos]

---

## Requirement Consistency

- [ ] CHK011 - ¿`PostCommentInput` en `schema.graphqls` (`targetType: CommentTargetType!`, `targetId: ID!` non-null) es consistente con el contrato (`targetType: CommentTargetType`, `targetId: ID` nullable)? La versión non-null hace imposible enviar un reply sin `targetType`/`targetId`. [**Conflict**, Contracts §Inputs vs schema.graphqls:162-175]
- [ ] CHK012 - ¿El orden de resultados de `getReplies` está especificado en la spec o el contrato, y es consistente con el orden definido para `getComments` (fecha DESC)? FR-001 define orden para raíz; FR-002 no lo define para respuestas. [Consistency, Gap, Spec §FR-001 vs FR-002]
- [ ] CHK013 - ¿Los `ErrorCode` devueltos por los switches de `voteComment` (`COMMENT_NOT_FOUND`, `SELF_VOTE_NOT_ALLOWED`, `USER_NOT_FOUND`) coinciden exactamente con la tabla de errores del contrato y con los casos de prueba de T042/T043? [Consistency, Contracts §Errores vs Tasks §T042-T043]
- [ ] CHK014 - ¿Los `ErrorCode` devueltos por `postComment` (`COMMENT_NOT_FOUND`, `COMMENT_CONTENT_INVALID`, `USER_NOT_FOUND`) coinciden exactamente con la tabla de errores del contrato y con los casos de prueba de T034? [Consistency, Contracts §Errores vs Tasks §T034]
- [ ] CHK015 - ¿El contrato y la spec son consistentes en que `REMOVE` sin voto previo es idempotente (sin error), tanto en US4-AC3 como en la sección de validaciones del contrato? [Consistency, Spec §US4-AC3 vs Contracts §Validaciones]

---

## Acceptance Criteria Quality

- [ ] CHK016 - ¿Los escenarios US4-AC2 ("voto reemplazado") y US4-AC3 ("voto retirado") cuantifican el valor de karma resultante, o solo describen el cambio en términos relativos ("se recalcula")? [Acceptance Criteria, Measurability, Spec §US4]
- [ ] CHK017 - ¿SC-003 ("karma refleja la suma en tiempo real") define explícitamente que la respuesta de cada mutación devuelve el karma post-operación, para que sea verificable como criterio de aceptación del test? [Acceptance Criteria, Clarity, Spec §SC-003]
- [ ] CHK018 - ¿SC-004 ("misma interfaz sin diferenciación de entidad destino") tiene un caso de aceptación que lo valide con `targetType: COURSE` y `targetType: QUESTION` en el mismo test suite? [Acceptance Criteria, Coverage, Spec §SC-004]

---

## Scenario Coverage

- [ ] CHK019 - ¿La spec o el contrato documentan el comportamiento de `getReplies` cuando el `Comment` devuelto tiene a su vez `replies` (tercer nivel)? ¿El campo `replies` del `Comment` retornado está poblado o es lista vacía? [Coverage, Spec §FR-002]
- [ ] CHK020 - ¿Está documentado el escenario en que `postComment` recibe simultáneamente `targetType`/`targetId` y `parentCommentId`? El contrato dice `ContentInvalid`, pero este caso no aparece como AC explícito en US2 ni US3. [Coverage, Edge Case, Gap, Contracts §Validaciones]
- [ ] CHK021 - ¿El edge case de concurrencia ("dos usuarios votan simultáneamente el mismo comentario") tiene un requisito técnico concreto en el contrato (transacción, lock optimista, unicidad DB) además de la mención en los edge cases de la spec? [Coverage, Edge Case, Spec §Edge Cases]
- [ ] CHK022 - ¿La spec cubre el comportamiento de `getComments` cuando `targetId` es un UUID válido pero no existe como entidad en el sistema? ¿Es lista vacía o error? [Coverage, Edge Case, Gap]

---

## Non-Functional Requirements

- [ ] CHK023 - ¿El contrato documenta que `authorId` y `voterId` deben coincidir con la identidad del usuario autenticado en la sesión, o queda implícito que cualquier cliente puede pasar cualquier UUID sin restricción? [Non-Functional, Security, Gap]
- [ ] CHK024 - ¿Hay un requisito de rendimiento documentado para los `@BatchMapping` de `karma`, `upvotes` y `downvotes` bajo carga de N comentarios, o se asume que las JPQL agregadas son suficientes sin baseline definido? [Non-Functional, Gap]
- [ ] CHK025 - ¿La decisión de no paginar comentarios en v1 tiene un criterio documentado (ej. máximo esperado de comentarios por hilo) que respalde el riesgo de retornar listas ilimitadas en producción? [Non-Functional, Assumption, Spec §Assumptions]

---

## Dependencies & Assumptions

- [ ] CHK026 - ¿La asunción de que `authorDisplayName` es un snapshot inmutable está reflejada en el contrato GraphQL como nota de comportamiento del campo, para que el cliente no asuma que siempre devuelve el nombre actual del usuario? [Assumption, Spec §Assumptions vs Contracts §Tipos]
- [ ] CHK027 - ¿La decisión de mantener comentarios huérfanos cuando se elimina una pregunta/curso está documentada como deuda técnica o riesgo explícito, más allá de la mención en edge cases? [Dependency, Assumption, Spec §Edge Cases]
- [ ] CHK028 - ¿La dependencia del sistema de autenticación existente para validar `authorId`/`voterId` está documentada con suficiente detalle (qué componente hace la validación, en qué capa) para que el revisor del PR pueda verificarla? [Dependency, Gap, Spec §Assumptions]

---

## Notes

- CHK011 es el único **conflicto de implementación activo**: el schema actual hace non-null `targetType` y `targetId`, lo que impide enviar un reply sin esos campos. Verificar si `PostCommentHandlerImpl` acepta ambos nulos cuando `parentCommentId` está presente, o si el schema debe corregirse.
- CHK004 y CHK012 son brechas de especificación que no bloquean el PR pero deben documentarse antes de iterar sobre esta feature.
- Items marcados `[Gap]` representan requisitos ausentes — evaluar si son out-of-scope intencional o un hueco real.
