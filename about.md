# Topic Practice System — Contexto de negocio

## Motivación

El crecimiento sostenido de certificaciones profesionales en tecnología (nube, desarrollo de
software, arquitecturas de sistemas) ha intensificado la demanda de herramientas de
autoaprendizaje estructurado. Las plataformas existentes se concentran en la provisión de
contenido —videos, lecturas, laboratorios— pero no abordan con profundidad el seguimiento
personalizado del dominio por área temática ni la identificación de brechas específicas de
conocimiento.

Los bancos de preguntas y simuladores de examen disponibles adolecen de una limitación
central: carecen de estructura pedagógica basada en tópicos y de mecanismos que adapten la
práctica al desempeño real del usuario. El resultado es un proceso de estudio poco eficiente,
donde el estudiante no sabe con claridad qué áreas domina ni cuáles requieren refuerzo
prioritario.

**Topic Practice System** surge para cubrir esta brecha: una plataforma de autoaprendizaje
centrada en evaluación continua, diagnóstico adaptativo y mejora progresiva, sin depender
de la provisión directa de contenido teórico.

---

## Problema que resuelve

> La ausencia de una plataforma que, sin reemplazar las fuentes de estudio externas, permita
> gestionar cursos basados en tópicos, evaluar el conocimiento mediante preguntas
> estructuradas y generar un análisis adaptativo del desempeño apoyado por inteligencia
> artificial.

El sistema está orientado a estudiantes que:

- Ya cuentan con materiales de estudio (documentación oficial, cursos, libros).
- Necesitan optimizar el tiempo restante antes de una certificación o evaluación.
- Requieren un enfoque estratégico basado en práctica focalizada y retroalimentación
  inmediata.

---

## Qué hace el sistema

### Gestión de cursos y tópicos

Un **curso** representa un dominio de conocimiento (p. ej., "AWS Solutions Architect") y se
organiza en **tópicos** discretos (p. ej., "IAM", "S3", "VPC"). Esta estructura jerárquica
permite al usuario estudiar por área temática en lugar de avanzar linealmente por contenido.

### Banco de preguntas por tópico

Cada tópico contiene preguntas de tipo `MULTIPLE_CHOICE` o `TRUE_FALSE`, cada una con sus
opciones de respuesta y una opción marcada como correcta. Las preguntas se consumen mediante
paginación cursor-based para soportar sesiones de práctica controladas.

### Registro y análisis de respuestas

Cuando el usuario responde una pregunta, el sistema:

1. Registra la respuesta (`UserAnswer`) con timestamp e indicador de corrección.
2. Recalcula automáticamente el `TopicProgress` del usuario para ese tópico.
3. Emite el progreso actualizado por suscripción WebSocket en tiempo real.

### Nivel de dominio por tópico (Mastery Level)

`TopicProgress` agrega las métricas de práctica y calcula un nivel de dominio:

| Nivel    | Descripción                                      |
|----------|--------------------------------------------------|
| `LOW`    | Tópico con bajo porcentaje de respuestas correctas |
| `MEDIUM` | Desempeño aceptable, requiere refuerzo           |
| `HIGH`   | Dominio sólido del tópico                        |

### Identificación de tópicos débiles

La query `getWeakTopics(userId)` expone los tópicos donde el usuario tiene menor dominio,
permitiendo priorizar el estudio donde el impacto es mayor.

### Búsqueda unificada

`searchCourseOrTopic(term)` permite localizar cursos y tópicos en una sola consulta mediante
un union type GraphQL, facilitando la navegación en catálogos de contenido extensos.

---

## Flujo principal de uso

```
Usuario crea / selecciona un curso
        │
        ▼
Navega los tópicos del curso
        │
        ▼
Practica preguntas de un tópico (paginadas)
        │
        ▼
Responde → sistema registra y recalcula progreso
        │
        ▼
Consulta tópicos débiles → prioriza el estudio
```

---

## Alcance actual y extensiones previstas

### Alcance actual (v1)

- CRUD de cursos, tópicos y preguntas vía GraphQL.
- Registro de respuestas y cálculo de `TopicProgress` en tiempo real.
- Query `getWeakTopics` para diagnóstico de brechas.
- Suscripción WebSocket `topicProgressUpdated` para actualizaciones en vivo.
- Búsqueda de cursos y tópicos por término.

### Extensiones previstas

- **Generación de preguntas con IA:** producir nuevas preguntas adaptadas al nivel del
  usuario mediante modelos de lenguaje, cubriendo las áreas con menor dominio.
- **Explicaciones generativas:** ante respuestas incorrectas, generar explicaciones
  contextualizadas que profundicen en el concepto fallado.
- **Simulación de examen adaptativo:** componer sesiones de práctica donde la selección
  de preguntas se ajuste dinámicamente al historial de desempeño.
- **Autenticación y multiusuario:** gestión de cuentas, historial persistente y
  comparativas entre usuarios.

---

## Stack tecnológico

| Componente        | Tecnología                                  |
|-------------------|---------------------------------------------|
| Lenguaje          | Java 25                                     |
| Framework         | Spring Boot 4 · Spring GraphQL              |
| Persistencia      | Spring Data JPA · PostgreSQL (producción)   |
| Migraciones       | Liquibase                                   |
| API               | GraphQL (queries, mutations, subscriptions) |
| Tiempo real       | WebSocket / Project Reactor (`Sinks`)       |
| Tests             | JUnit 5 · Mockito · ArchUnit                |

La arquitectura interna sigue un modelo **hexagonal con CQRS** (patrón Handler), donde los
resolvers GraphQL actúan como adaptadores de entrada que delegan toda la lógica a handlers
de comando o consulta, manteniendo una dirección de dependencia estricta:
`resolvers → handlers → jpa`.
