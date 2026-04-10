---
applyTo: "src/main/java/**/jpa/**/*.java"
---

# JPA Entities y Repositories — lineamientos de creación

La capa `jpa/` es el **conector de salida**. Mapea el esquema relacional al modelo Java.
No conoce ni handlers ni resolvers. Solo Spring Data y Jakarta Persistence.

---

## Estructura de paquetes

```
jpa/
├── entities/   ← clases @Entity + enums de dominio
└── repositories/ ← interfaces @Repository que extienden JpaRepository
```

Cada tabla tiene exactamente **una entidad** y **un repositorio**.

---

## Entidades — patrón base

```java
@Entity
@Table(name = "courses")          // ← nombre de tabla en snake_case, igual al SQL de Liquibase
public class CourseEntity {

    @Id
    @UuidGenerator                // ← siempre UUID generado por Hibernate, nunca auto-increment
    private UUID id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(columnDefinition = "TEXT")  // ← TEXT para contenido largo
    private String description;

    // getters y setters explícitos — un par por campo, en orden
    public UUID getId()           { return id; }
    public void setId(UUID id)    { this.id = id; }

    public String getName()               { return name; }
    public void setName(String name)      { this.name = name; }

    public String getDescription()                    { return description; }
    public void setDescription(String description)    { this.description = description; }
}
```

### Convenciones de campos

| Tipo de dato | Anotación JPA |
|---|---|
| Texto corto (`VARCHAR`) | `@Column(nullable = false)` |
| Texto largo (`TEXT`) | `@Column(columnDefinition = "TEXT")` |
| Enum | `@Enumerated(EnumType.STRING)` + `@Column(nullable = false)` |
| Timestamp | `@Column(nullable = false)` con tipo `LocalDateTime` |
| Boolean | `@Column(nullable = false)` con tipo `boolean` (primitivo) |
| FK obligatoria | `@ManyToOne(fetch = FetchType.LAZY)` + `@JoinColumn(name = "tabla_id", nullable = false)` |

---

## Relaciones entre entidades

Todas las asociaciones usan **`FetchType.LAZY`**. Nunca `EAGER`.

### ManyToOne (hijo → padre)

```java
// TopicEntity → CourseEntity
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "course_id", nullable = false)   // ← nombre de la columna FK en la tabla
private CourseEntity course;
```

El nombre de la columna FK siempre es `<entidad_padre_en_singular>_id`, igual que en el SQL de Liquibase.

### Relación con múltiples FKs (tabla de unión o tabla de hechos)

```java
// UserAnswerEntity tiene 3 FKs
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "user_id", nullable = false)
private UserEntity user;

@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "question_id", nullable = false)
private QuestionEntity question;

@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "selected_option_id", nullable = false)
private AnswerOptionEntity selectedOption;
```

### ❌ No usar `@OneToMany` ni colecciones en entidades

Las colecciones bidireccionales generan queries adicionales no controladas. En su lugar,
el repositorio del lado hijo provee los métodos de consulta necesarios.

```java
// ❌ PROHIBIDO en CourseEntity
@OneToMany(mappedBy = "course")
private List<TopicEntity> topics;

// ✅ Consultar desde el repositorio hijo
topicRepository.findByCourseId(courseId);
```

---

## Campos calculados con @Transient

Los valores derivados de otros campos se exponen con `@Transient` — no se persisten en la BD:

```java
// TopicProgressEntity — masteryLevel se calcula a partir de masteryScore
@Transient
public MasteryLevel getMasteryLevel() {
    return MasteryLevel.from(masteryScore);   // lógica de derivación en el enum
}
```

La lógica de cálculo vive en el **enum**, no en la entidad:

```java
public enum MasteryLevel {
    LOW,    // 0 – 40
    MEDIUM, // 41 – 70
    HIGH;   // 71 – 100

    public static MasteryLevel from(int score) {
        if (score <= 40) return LOW;
        if (score <= 70) return MEDIUM;
        return HIGH;
    }
}
```

---

## Enums de dominio

Los enums que representan categorías persistidas van en `jpa/entities/` junto a sus entidades.
Se persisten siempre como `STRING`, nunca como ordinal:

```java
// jpa/entities/QuestionType.java
public enum QuestionType {
    MULTIPLE_CHOICE,
    TRUE_FALSE
}

// En la entidad:
@Enumerated(EnumType.STRING)   // ← siempre STRING, nunca ORDINAL
@Column(nullable = false)
private QuestionType type;
```

---

## Repositorios — patrón base

```java
@Repository                                                      // ← anotación obligatoria
public interface CourseRepository extends JpaRepository<CourseEntity, UUID> {

    boolean existsByName(String name);                           // ← derived query

    List<CourseEntity> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String nameTerm, String descriptionTerm);            // ← búsqueda full-text simple
}
```

### Reglas

- Extender siempre `JpaRepository<EntidadEntity, UUID>` — el ID es siempre `UUID`
- `@Repository` en todas las interfaces
- Solo los **handlers** acceden a repositorios (excepción: `@BatchMapping` en `QuestionResolver`)

---

## Métodos de repositorio — cuándo usar cada forma

### Derived queries (preferido)

Spring Data genera el SQL a partir del nombre del método. Usar cuando la condición es simple:

```java
// Verificar existencia
boolean existsByName(String name);
boolean existsByUserId(UUID userId);

// Buscar por FK
List<TopicEntity> findByCourseId(UUID courseId);
Optional<TopicProgressEntity> findByUserIdAndTopicId(UUID userId, UUID topicId);

// Búsqueda con rango
List<TopicProgressEntity> findByUserIdAndMasteryScoreLessThanEqual(UUID userId, int maxScore);

// Conteo por FK navegando relaciones (Spring Data resuelve el JOIN)
long countByUserIdAndQuestionTopicId(UUID userId, UUID topicId);
long countByUserIdAndQuestionTopicIdAndIsCorrectTrue(UUID userId, UUID topicId);
```

### @Query JPQL (cuando el nombre sería ilegible o se necesita ORDER BY / paginación)

```java
// Con Pageable para paginación cursor-based
@Query("""
        SELECT q FROM QuestionEntity q
        WHERE q.topic.id = :topicId
        ORDER BY q.id
        """)
List<QuestionEntity> findByTopicId(UUID topicId, Pageable pageable);
```

Usar `@Query` JPQL (no SQL nativo) para mantener portabilidad entre H2 y PostgreSQL.

### findByXxxIn — batch loading para @BatchMapping

```java
// Carga todas las opciones de una lista de preguntas en una sola query
List<AnswerOptionEntity> findByQuestionIdIn(List<UUID> questionIds);

// Recuperar múltiples entidades por lista de IDs
List<QuestionEntity> findByIdIn(List<UUID> ids);
```

Comentar con `// GRAPHQL FEATURE: ...` cuando el método existe específicamente
para resolver un problema de N+1 o un feature de GraphQL:

```java
// GRAPHQL FEATURE: batch loading de opciones — evita N+1 en QuestionResolver
List<AnswerOptionEntity> findByQuestionIdIn(List<UUID> questionIds);
```

---

## Correspondencia entidad ↔ tabla ↔ migración Liquibase

Cada entidad tiene su tabla creada por una migración Liquibase numerada.
El nombre de la tabla en `@Table(name = "...")` debe ser **idéntico** al `CREATE TABLE` del SQL:

```
CourseEntity        → @Table(name = "courses")       → 001-create-courses.sql
TopicEntity         → @Table(name = "topics")        → 002-create-topics.sql
QuestionEntity      → @Table(name = "questions")     → 003-create-questions.sql
AnswerOptionEntity  → @Table(name = "answer_options")→ 004-create-answer-options.sql
```

Al agregar una entidad nueva, crear primero la migración SQL y luego la entidad.

---

## Checklist para entidad + repositorio nuevos

```
Migración (antes de tocar Java):
  □ Crear NNN-create-<tabla>.sql con el DDL completo
  □ Registrar el changeset en db.changelog-master.xml

Entidad (jpa/entities/):
  □ Clase pública con @Entity y @Table(name = "nombre_tabla")
  □ Campo id: UUID con @Id y @UuidGenerator
  □ Cada columna NOT NULL del SQL tiene @Column(nullable = false) en Java
  □ Relaciones ManyToOne con FetchType.LAZY y @JoinColumn con el nombre de la FK
  □ Enums con @Enumerated(EnumType.STRING)
  □ Getters y setters explícitos para todos los campos
  □ Campos calculados con @Transient, lógica en el enum si aplica

Repositorio (jpa/repositories/):
  □ Interface pública con @Repository
  □ Extiende JpaRepository<XxxEntity, UUID>
  □ Solo métodos que ya necesita un handler existente o por crear
  □ Derived queries para condiciones simples
  □ @Query JPQL para ORDER BY, paginación o condiciones complejas
  □ Comentario // GRAPHQL FEATURE: cuando el método resuelve un N+1
```

---

## Antipatrones

```java
// ❌ Auto-increment en lugar de UUID
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;                    // PROHIBIDO — usar UUID + @UuidGenerator

// ❌ FetchType.EAGER
@ManyToOne(fetch = FetchType.EAGER) // PROHIBIDO — siempre LAZY
private CourseEntity course;

// ❌ Enum persistido como ORDINAL
@Enumerated(EnumType.ORDINAL)       // PROHIBIDO — usar STRING
private QuestionType type;

// ❌ Colección bidireccional en la entidad
@OneToMany(mappedBy = "course")
private List<TopicEntity> topics;   // PROHIBIDO — consultar desde el repositorio hijo

// ❌ Lógica de negocio en la entidad
public boolean isPassing() {
    return this.masteryScore >= 70; // PROHIBIDO — la lógica de negocio va en el handler
}

// ❌ Repositorio sin @Repository
public interface CourseRepository extends JpaRepository<CourseEntity, UUID> {}
// PROHIBIDO — siempre anotar con @Repository

// ❌ SQL nativo en @Query sin necesidad
@Query(value = "SELECT * FROM courses WHERE name = :name", nativeQuery = true)
// PROHIBIDO — usar JPQL salvo casos excepcionales documentados
```
