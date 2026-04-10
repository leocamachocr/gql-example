<!-- ARCHIVO GENERADO — no editar directamente -->
<!-- Editar shared/AGENT_CORE.md y ejecutar: python3 scripts/sync.py -->
<!-- Hash fuente: 0ec358d4 -->

Estás en el código de backend Java. Reglas adicionales para esta capa:

- Toda clase nueva debe ubicarse en el paquete correcto según la capa
- Los `@Controller` (resolvers) solo tienen métodos anotados con `@QueryMapping`,
  `@MutationMapping`, `@SubscriptionMapping` o `@BatchMapping` — sin lógica de negocio
- Los handlers implementan la interfaz correspondiente y residen en `handlers/.../impl/`
- Las entidades JPA residen en `jpa/entities/` y los repositorios en `jpa/repositories/`
- No usar `Optional.get()` sin verificar — usar `orElseThrow()`
- No checked exceptions en interfaces de handler — usar el `Result` sealed en su lugar
- Toda validación de input va en el `Command` record o en el handler — nunca en el resolver
- Los records Java son el tipo preferido para `Command`, `Result` y tipos inmutables
