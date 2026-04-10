---
applyTo: "src/main/java/**/graphql/**/*.java,src/main/resources/graphql/*.graphqls"
---

# GraphQL Resolvers — lineamientos de creación

Los resolvers son **adaptadores de entrada**. Traducen operaciones GraphQL a llamadas
a handlers. No contienen lógica de negocio ni acceden a repositorios directamente
(excepción documentada: `QuestionResolver` usa `AnswerOptionRepository` para `@BatchMapping`).

---

## Proceso para agregar un endpoint nuevo (schema-first)

Siempre el schema primero:

```
1. Agregar el tipo/query/mutation en schema.graphqls
2. Crear el record input en graphql/types/ (si aplica)
3. Implementar el método en el resolver con la anotación correcta
4. Agregar el test en @SpringBootTest con mock del handler
```

---

## Estructura del resolver

```java
// graphql/resolvers/CourseResolver.java
@Controller                                         // ← siempre @Controller, nunca @Service
public class CourseResolver {

    private final GetCoursesQuery getCoursesQuery;  // ← inyección por constructor, no @Autowired
    private final CreateCourseHandler createCourseHandler;

    public CourseResolver(GetCoursesQuery getCoursesQuery,
                          CreateCourseHandler createCourseHandler) {
        this.getCoursesQuery = getCoursesQuery;
        this.createCourseHandler = createCourseHandler;
    }

    // GRAPHQL FEATURE: getCourses          ← comentario obligatorio por cada método
    @QueryMapping
    public List<CourseEntity> getCourses() {
        return switch (getCoursesQuery.query()) {
            case GetCoursesQuery.Result.Success s -> s.courses();
        };
    }
}
```

**Convenciones obligatorias:**
- `@Controller` en la clase (Spring GraphQL lo detecta automáticamente)
- Inyección de handlers por **constructor**, no con `@Autowired` en campo
- Comentario `// GRAPHQL FEATURE: <nombreDelCampo>` antes de cada método
- Un resolver agrupa operaciones del mismo dominio (Courses, Topics, Questions…)

---

## Query (`@QueryMapping`)

El nombre del método **debe coincidir exactamente** con el campo en el schema.

```graphql
# schema.graphqls
type Query {
  getCourse(id: ID!): Course
}
```

```java
@QueryMapping
public CourseEntity getCourse(@Argument UUID id) {   // ← nombre idéntico al campo del schema
    return switch (getCourseQuery.query(id)) {
        case GetCourseQuery.Result.Success s    -> s.course();
        case GetCourseQuery.Result.NotFound ignored ->
            throw BaseException.builder().code(ErrorCode.COURSE_NOT_FOUND).build();
    };
}
```

---

## Mutation (`@MutationMapping`)

Los inputs del schema se mapean a un `record` en `graphql/types/`:

```graphql
# schema.graphqls
type Mutation {
  createCourse(input: CourseInput!): Course!
}

input CourseInput {
  name: String!
  description: String
}
```

```java
// graphql/types/CourseInput.java
public record CourseInput(String name, String description) {}
```

```java
// En el resolver
@MutationMapping
public CourseEntity createCourse(@Argument CourseInput input) {
    var command = new CreateCourseHandler.Command(input.name(), input.description());
    return switch (createCourseHandler.handle(command)) {
        case CreateCourseHandler.Result.Success s       -> s.course();
        case CreateCourseHandler.Result.NameAlreadyExists ignored ->
            throw BaseException.builder().code(ErrorCode.NAME_ALREADY_EXISTS).build();
    };
}
```

---

## Subscription (`@SubscriptionMapping`)

Retorna `Flux<T>`. El `Flux` viene de un `Sinks.Many` en el handler de recálculo:

```graphql
# schema.graphqls
type Subscription {
  topicProgressUpdated(userId: ID!, topicId: ID!): TopicProgress!
}
```

```java
@SubscriptionMapping
public Flux<TopicProgressEntity> topicProgressUpdated(@Argument UUID userId,
                                                       @Argument UUID topicId) {
    return recalculateProgressHandler.getProgressSink()
            .asFlux()
            .filter(p -> p.getUser().getId().equals(userId)
                    && p.getTopic().getId().equals(topicId));
}
```

---

## @BatchMapping — resolver de relaciones (evita N+1)

Usado cuando un tipo GraphQL tiene un campo de colección que requiere una segunda consulta.
Spring GraphQL los agrupa y los ejecuta **una sola vez** para todos los objetos padre.

```graphql
# schema.graphqls
type Question {
  options: [AnswerOption]   # ← este campo dispara el BatchMapping
}
```

```java
@BatchMapping(typeName = "Question", field = "options")
public Map<QuestionEntity, List<AnswerOptionEntity>> options(List<QuestionEntity> questions) {
    var ids = questions.stream().map(QuestionEntity::getId).toList();
    var allOptions = answerOptionRepository.findByQuestionIdIn(ids);  // una sola query
    var byQuestion = allOptions.stream()
            .collect(Collectors.groupingBy(opt -> opt.getQuestion().getId()));
    return questions.stream().collect(Collectors.toMap(
            q -> q,
            q -> byQuestion.getOrDefault(q.getId(), List.of())));
}
```

**Excepción de arquitectura documentada:** `@BatchMapping` justifica que `QuestionResolver`
acceda a `AnswerOptionRepository` directamente. Es la única excepción permitida.

---

## Union types

El schema define el union; el resolver retorna `List<Object>` con las entidades concretas.
Spring GraphQL resuelve `__typename` automáticamente a partir del tipo Java en runtime.

```graphql
union SearchResult = Course | Topic

type Query {
  searchCourseOrTopic(term: String!): [SearchResult!]!
}
```

```java
@QueryMapping
public List<Object> searchCourseOrTopic(@Argument String term) {
    return switch (searchQuery.query(term)) {
        case SearchQuery.Result.Success s -> s.results().stream()
                .map(this::unwrap)
                .toList();
    };
}

// Devolver la entidad concreta para que Spring GraphQL resuelva __typename
private Object unwrap(SearchResult result) {
    return switch (result) {
        case SearchResult.CourseResult cr -> cr.course();   // → __typename: "Course"
        case SearchResult.TopicResult tr  -> tr.topic();    // → __typename: "Topic"
    };
}
```

---

## Paginación cursor-based

El schema sigue el patrón Connection/Edge/PageInfo estándar de GraphQL:

```graphql
type QuestionConnection {
  edges: [QuestionEdge!]!
  pageInfo: PageInfo!
}
type QuestionEdge {
  node: Question!
  cursor: String!
}
type PageInfo {
  hasNextPage: Boolean!
  endCursor: String
}
```

Los records de Connection, Edge y PageInfo viven en `graphql/types/`.
El cursor se codifica en Base64. El handler recibe los parámetros `first` y `after`
y devuelve la lista + `hasNextPage` + `endCursor` como parte de su `Result.Success`.

---

## Manejo de errores

Los errores de negocio siempre se lanzan vía `BaseException` desde el resolver.
`GraphQlExceptionHandler` los captura y los convierte a errores GraphQL estructurados
con extensiones `code` y `httpStatus`:

```java
// ✅ Patrón correcto: switch exhaustivo + throw en el brazo de error
return switch (handler.handle(command)) {
    case MyHandler.Result.Success s -> s.value();
    case MyHandler.Result.NotFound ignored ->
        throw BaseException.builder().code(ErrorCode.RESOURCE_NOT_FOUND).build();
};

// La respuesta GraphQL resultante incluye:
// { "errors": [{ "extensions": { "code": "RESOURCE_NOT_FOUND", "httpStatus": 404 } }] }
```

```java
// ❌ Nunca retornar null para señalar error
case MyHandler.Result.NotFound ignored -> null;  // PROHIBIDO

// ❌ Nunca lanzar RuntimeException genérica
case MyHandler.Result.NotFound ignored ->
    throw new RuntimeException("not found");  // PROHIBIDO — usar BaseException
```

---

## Input types

Cada `input` del schema tiene un `record` equivalente en `graphql/types/`:

```
schema input   →   graphql/types/<Nombre>Input.java  (record)
```

```java
// graphql/types/AnswerInput.java
public record AnswerInput(UUID userId, UUID questionId, UUID selectedOptionId) {}
```

Spring GraphQL mapea automáticamente los campos del `input` al record por nombre.
Los campos `ID!` del schema se reciben como `UUID` en Java.

---

## Test del resolver

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class MiResolverTest {

    @Autowired
    private ExecutionGraphQlService graphQlService;

    private GraphQlTester graphQlTester;

    @MockitoBean
    private MiHandler miHandler;              // mock de cada handler que usa el resolver

    @BeforeEach
    void setup() {
        graphQlTester = ExecutionGraphQlServiceTester.create(graphQlService);
    }

    @Test
    void miQuery_retorna_resultado_esperado() {
        when(miHandler.handle(any())).thenReturn(new MiHandler.Result.Success(...));

        graphQlTester.document("""
                query {
                    miQuery { campo }
                }
                """)
                .execute()
                .path("miQuery.campo").entity(String.class).isEqualTo("valor esperado");
    }

    @Test
    void miQuery_retorna_error_cuando_not_found() {
        when(miHandler.handle(any())).thenReturn(new MiHandler.Result.NotFound());

        graphQlTester.document("query { miQuery { campo } }")
                .execute()
                .errors()
                .satisfy(errors -> {
                    var ext = errors.get(0).getExtensions();
                    assert "RESOURCE_NOT_FOUND".equals(ext.get("code"));
                });
    }
}
```

---

## Checklist para un endpoint nuevo

```
Schema (schema.graphqls):
  □ Agregar el campo en Query, Mutation o Subscription según el tipo
  □ Definir el tipo input si recibe parámetros complejos
  □ Definir el tipo de retorno si es nuevo

Java:
  □ Crear record en graphql/types/ para cada input del schema
  □ Agregar el método al resolver con la anotación correcta
  □ Comentario // GRAPHQL FEATURE: <campo> antes del método
  □ switch exhaustivo sobre el Result del handler
  □ throw BaseException para cada caso de error

Test:
  □ @MockitoBean para cada handler nuevo que usa el resolver
  □ Test del caso exitoso
  □ Test de cada caso de error (verifica extensions.code)
```

---

## Antipatrones frecuentes

```java
// ❌ Lógica de negocio en el resolver
@QueryMapping
public CourseEntity getCourse(@Argument UUID id) {
    var entity = courseRepository.findById(id).orElseThrow(); // PROHIBIDO
    if (entity.getName().isBlank()) { ... }                   // PROHIBIDO
    return entity;
}

// ❌ Repositorio inyectado (sin ser @BatchMapping documentado)
@Controller
public class TopicResolver {
    private final TopicRepository topicRepository; // PROHIBIDO
}

// ❌ @Service en lugar de @Controller
@Service                     // PROHIBIDO — Spring GraphQL no lo detecta como resolver
public class CourseResolver { ... }

// ❌ Nombre de método que no coincide con el campo del schema
@QueryMapping
public List<CourseEntity> getAllCourses() { ... }  // PROHIBIDO si el schema dice getCourses

// ❌ Return null para caso de error
case GetCourseQuery.Result.NotFound ignored -> null;  // PROHIBIDO
```
