---
applyTo: "src/main/java/**/handlers/**/*.java"
---

# Handlers — lineamientos de creación

Los handlers son el **núcleo de negocio**. Toda la lógica de dominio vive aquí.
Los resolvers GraphQL son adaptadores de entrada que solo delegan a handlers.

---

## Estructura obligatoria de una interfaz handler

Cada handler define **tres elementos** dentro de la interfaz:

```java
// handlers/commands/CreateCourseHandler.java
public interface CreateCourseHandler {

    // (1) Entrada: datos mínimos para ejecutar el caso de uso
    record Command(String name, String description) {}

    // (2) Todos los resultados posibles — sellados, exhaustivos
    sealed interface Result {
        record Success(CourseEntity course)  implements Result {}
        record AlreadyExists()               implements Result {}
    }

    // (3) Contrato del caso de uso
    Result handle(Command command);
}
```

**Por qué `sealed interface Result`:**
- El compilador obliga al caller (resolver) a manejar **todos** los casos en el `switch`
- Agregar un nuevo caso de resultado rompe en compilación todos los callers desactualizados
- Elimina excepciones para flujos de negocio esperados (`NotFound`, `AlreadyExists`, etc.)

---

## Commands vs Queries (CQRS)

| Aspecto | Command | Query |
|---|---|---|
| Paquete | `handlers/commands/` | `handlers/queries/` |
| Método del contrato | `handle(Command)` | `query(...)` |
| Modifica estado | Sí | No |
| Entrada | Siempre `record Command` | Puede ser tipo primitivo/simple |

```java
// Query — solo lectura, parámetro simple sin Command wrapper
public interface GetCourseQuery {

    Result query(UUID courseId);

    sealed interface Result {
        record Success(CourseEntity course) implements Result {}
        record NotFound()                   implements Result {}
    }
}
```

---

## Implementación

La implementación es un `@Component` en el subpaquete `impl/`:

```java
// handlers/commands/impl/CreateCourseHandlerImpl.java
@Component
public class CreateCourseHandlerImpl implements CreateCourseHandler {

    @Autowired
    private CourseRepository repository;

    @Override
    public Result handle(Command command) {
        // 1. Verificar invariantes de negocio — retornar Result, NO lanzar excepción
        if (repository.findByName(command.name()).isPresent()) {
            return new Result.AlreadyExists();
        }

        // 2. Persistir
        var entity = new CourseEntity();
        entity.setId(UUID.randomUUID());
        entity.setName(command.name());
        entity.setDescription(command.description());

        return new Result.Success(repository.save(entity));
    }
}
```

### Reglas de implementación

- **Un único método público** (`handle` o `query`). Los helpers son `private`
- **No lanzar `BaseException` desde el handler** — modelar el error como `Result`
- Los parámetros solo pueden ser tipos del paquete `commands`/`queries` o `jpa.entities`
- Los tipos de retorno solo pueden ser tipos del paquete `commands`/`queries` o `java.*`
- `@Autowired` solo sobre repositorios JPA u otros handlers — nunca sobre resolvers

---

## Composición de handlers

Un handler puede inyectar y llamar a otro handler para reutilizar lógica:

```java
@Component
public class AnswerQuestionHandlerImpl implements AnswerQuestionHandler {

    @Autowired
    private UserAnswerRepository userAnswerRepo;

    @Autowired
    private RecalculateProgressHandler recalculateProgressHandler; // ← otro handler

    @Override
    public Result handle(Command command) {
        // ... lógica principal ...

        // Delegar al handler de recalculo — nunca duplicar esa lógica aquí
        recalculateProgressHandler.handle(
            new RecalculateProgressHandler.Command(answer.getUser(), answer.getQuestion().getTopic())
        );

        return new Result.Success(answer, progress);
    }
}
```

---

## Qué va en `Result` y qué NO

```java
// ✅ Casos de negocio esperados → Result
sealed interface Result {
    record Success(CourseEntity course)   implements Result {}
    record NotFound()                     implements Result {}    // ← recurso no existe
    record AlreadyExists()                implements Result {}    // ← violación de unicidad
    record InvalidFields(String... fields) implements Result {}  // ← validación de entrada
}

// ❌ NO: excepciones para flujos de negocio esperados
public Result handle(Command command) {
    if (repository.findByName(name).isPresent()) {
        throw new RuntimeException("Already exists"); // PROHIBIDO en handler
    }
}
```

**`BaseException` solo se lanza desde el resolver**, en el brazo del `switch` que corresponde
al resultado de error:

```java
// En el resolver (adaptador de entrada) — NO en el handler
return switch (handler.handle(command)) {
    case CreateCourseHandler.Result.Success s    -> s.course();
    case CreateCourseHandler.Result.AlreadyExists ignored ->
        throw BaseException.builder().code(ErrorCode.COURSE_ALREADY_EXISTS).build();
};
```

---

## Validaciones de entrada

Las validaciones de campos requeridos o formato van en el handler, **antes** de acceder a la base de datos, y se retornan como `Result`:

```java
@Override
public Result handle(Command command) {
    // Validar antes de tocar el repositorio
    var invalid = checkRequiredFields(command);
    if (invalid != null) return invalid;

    // ... resto de la lógica
}

private Result.InvalidFields checkRequiredFields(Command command) {
    var missing = new ArrayList<String>();
    if (command.name() == null || command.name().isBlank()) missing.add("name");
    if (command.description() == null)                       missing.add("description");
    return missing.isEmpty() ? null : new Result.InvalidFields(missing.toArray(new String[0]));
}
```

---

## Checklist para un nuevo caso de uso

```
□ Crear la interfaz en handlers/commands/ o handlers/queries/
    □ record Command(...) con los campos necesarios (solo en commands)
    □ sealed interface Result con TODOS los casos posibles
    □ Método handle(Command) o query(...) según el tipo

□ Crear la implementación en handlers/commands/impl/ o handlers/queries/impl/
    □ @Component en la clase
    □ implements <NombreHandler>
    □ Un solo método public (@Override)
    □ Helpers como private

□ Actualizar el resolver GraphQL correspondiente
    □ @MockitoBean del nuevo handler en el test del resolver
    □ switch exhaustivo sobre el Result

□ Si se introduce un nuevo error de negocio:
    □ Agregar la constante en ErrorCode con código en el rango correcto
```

---

## Antipatrones frecuentes

```java
// ❌ Lógica de negocio en el resolver
@QueryMapping
public CourseEntity getCourse(@Argument UUID id) {
    var entity = courseRepository.findById(id).orElseThrow(); // PROHIBIDO
    return entity;
}

// ❌ Más de un método público en el handler impl
@Component
public class MyHandlerImpl implements MyHandler {
    public Result handle(Command c) { ... }
    public boolean validate(Command c) { ... } // PROHIBIDO — debe ser private
}

// ❌ Repositorio inyectado en el resolver
@Controller
public class CourseResolver {
    @Autowired
    private CourseRepository repo; // PROHIBIDO (excepto @BatchMapping documentado)
}

// ❌ switch no exhaustivo sobre Result
return switch (handler.handle(cmd)) {
    case MyHandler.Result.Success s -> s.value();
    // falta cubrir Result.NotFound → error de compilación intencional
};
```
