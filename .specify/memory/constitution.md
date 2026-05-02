<!--
SYNC IMPACT REPORT
==================
Version change: (template) → 1.0.0 (ratificación inicial)
Modified principles: Todos los tokens placeholder reemplazados con definiciones concretas:
  - [PRINCIPLE_1_NAME] → I. Arquitectura Hexagonal por Capas
  - [PRINCIPLE_2_NAME] → II. Handler Pattern — Command / Sealed Result
  - [PRINCIPLE_3_NAME] → III. GraphQL como Adaptador de Entrada (NON-NEGOTIABLE)
  - [PRINCIPLE_4_NAME] → IV. Disciplina de Tests
  - [PRINCIPLE_5_NAME] → V. Simplicidad sobre Elegancia
  - [SECTION_2_NAME]   → Restricciones del Stack
  - [SECTION_3_NAME]   → Flujo de Desarrollo y Calidad
Added sections: Ninguna
Removed sections: Ninguna
Templates requiring updates:
  ✅ plan-template.md — "Constitution Check" es genérico; compatible con los gates definidos
  ✅ spec-template.md — Sin referencias directas a la constitución
  ✅ tasks-template.md — Sin referencias directas a la constitución
Deferred TODOs: Ninguno
-->

# topic-practice-system Constitution

## Core Principles

### I. Arquitectura Hexagonal por Capas

La dirección de dependencias es **unidireccional e inmutable**: `resolvers` → `handlers` → `jpa`.
Ninguna capa puede importar tipos de una capa superior. Los handlers dependen **solo de interfaces**
(repositorios JPA y puertos en `handlers/ports/`). Esta regla está verificada por ArchUnit en cada
build y no admite excepciones salvo las documentadas explícitamente en `CLAUDE.md`.

**No está permitido:**
- Importar desde `resolvers` en cualquier otra capa
- Importar desde `handlers` en la capa `jpa`
- Agregar lógica de negocio fuera de `handlers/`

### II. Handler Pattern — Command / Sealed Result (NON-NEGOTIABLE)

Todo caso de uso DEBE expresarse como una interfaz handler con:
- Un `record Command(...)` con los parámetros de entrada
- Un `sealed interface Result` con todos los casos de retorno posibles

Las implementaciones residen en `handlers/.../impl/`. Ningún handler puede retornar `null` ni
lanzar excepciones checked como señal de flujo. Los casos de error son variantes del `Result`,
nunca excepciones no verificadas en la firma de la interfaz.

### III. GraphQL como Adaptador de Entrada (NON-NEGOTIABLE)

Los resolvers (`@Controller` con `@QueryMapping`, `@MutationMapping`, `@SubscriptionMapping`,
`@BatchMapping`) son **exclusivamente adaptadores**: reciben argumentos GraphQL, construyen un
`Command`, delegan al handler y resuelven el `Result` mediante un `switch` exhaustivo.

**Reglas:**
- El `switch` sobre `Result` DEBE cubrir todos los casos; no se permiten ramas `default` como
  sustituto de cobertura explícita
- Los errores se señalizan lanzando `BaseException.builder().code(ErrorCode.XXX).build()`
- `GraphQlExceptionHandler` traduce `BaseException` a errores GraphQL estructurados con
  extensión `code` y `httpStatus`

### IV. Disciplina de Tests

Los tests DEBEN pasar (`./gradlew test`) antes de declarar una tarea terminada.
ArchUnit valida la arquitectura en cada ejecución; sus tests NO pueden ser ignorados sin
documentar la excepción en `CLAUDE.md`. Reglas por tipo de test:

| Tipo             | Anotación requerida                    | Restricción                           |
|------------------|----------------------------------------|---------------------------------------|
| Unit (handler)   | `@ExtendWith(MockitoExtension.class)`  | Sin Spring context                    |
| GraphQL resolver | `@SpringBootTest(webEnvironment=NONE)` | Usar `ExecutionGraphQlServiceTester`  |
| Arquitectura     | `ArchitectureTest` (ArchUnit)          | `failOnEmptyShould=false`             |

El perfil `test` usa H2 con `MODE=PostgreSQL` y Liquibase habilitado.
Handlers dependientes en tests de resolver se declaran como `@MockitoBean`.

### V. Simplicidad sobre Elegancia

Ante dos soluciones de resultado equivalente, se elige la más simple. YAGNI aplica: no se
diseña para requisitos hipotéticos futuros. Las abstracciones prematuras y los patrones añadidos
sin un caso de uso concreto DEBEN ser justificados o rechazados en revisión. Tres líneas similares
son preferibles a una abstracción prematura.

## Restricciones del Stack

El stack es fijo para todos los módulos del proyecto:

| Componente        | Tecnología                              |
|-------------------|-----------------------------------------|
| Lenguaje          | Java 25                                 |
| Framework         | Spring Boot 4 + Spring GraphQL          |
| Persistencia      | Spring Data JPA + PostgreSQL (prod)     |
| Migraciones       | Liquibase                               |
| Testing           | JUnit 5 + Mockito + ArchUnit 1.4.0      |
| Build             | Gradle Kotlin DSL                       |
| Runtime local     | H2 en memoria (perfil `test`)           |

Cambios de stack DEBEN ser aprobados por el equipo y documentados con una nueva versión
de esta constitución (MINOR o MAJOR según impacto).

Los changesets Liquibase son **inmutables** una vez mergeados. Nuevas tablas requieren
dos pasos: crear el SQL + registrarlo en el XML maestro. Un changeset, una responsabilidad.

## Flujo de Desarrollo y Calidad

**Antes de abrir un PR:**
- `./gradlew test` pasa sin errores ni warnings de compilación
- No hay `TODO` sin resolver en el código entregado
- Nuevas tablas tienen su migración Liquibase creada y registrada en el XML maestro
- Tests de resolver usan `@SpringBootTest` con `ExecutionGraphQlServiceTester`

**Revisión de PR:**
- Cada PR verifica cumplimiento de los principios I–V
- Las violaciones de arquitectura detectadas por ArchUnit bloquean el merge
- La complejidad añadida DEBE estar justificada en la descripción del PR

**Commits:** Conventional Commits en inglés (`feat:`, `fix:`, `refactor:`, `docs:`).
Un commit por unidad de cambio coherente. Nunca commit directo a `main`.

## Governance

Esta constitución tiene precedencia sobre cualquier otra guía de estilo o práctica del proyecto.
Las enmiendas requieren:

1. Propuesta documentada con motivación y plan de migración si aplica
2. Aprobación del equipo técnico
3. Actualización del número de versión según semántica:
   - **MAJOR**: Remoción o redefinición incompatible de principios existentes
   - **MINOR**: Nuevo principio, sección o expansión material de guía
   - **PATCH**: Clarificaciones, correcciones de redacción, refinamientos no semánticos

Las revisiones de cumplimiento ocurren en cada PR. Para guía de runtime, ver `CLAUDE.md`
en la raíz del repositorio y los archivos `.github/instructions/*.instructions.md`.

**Version**: 1.0.0 | **Ratified**: 2026-05-02 | **Last Amended**: 2026-05-02
