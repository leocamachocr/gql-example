# Feature Specification: Sistema de Comentarios con Karma

**Feature Branch**: `001-comment-forum-karma`
**Created**: 2026-05-02
**Status**: Draft
**Input**: User description: "Cree un componente de comentarios donde los usuarios puedan interactuar contestando y respondiendo a otros comentarios, de esta forma se puede crear un tipo de foro, estos comentarios pertenecerán a una pregunta o a un curso, por lo que no los ligue de forma directa con otra entidad, esta relacion se dará por una entidad intermedia para que se puedan emplear en distintos temas, cada comentario tendrá karma el karma será positivo o negativo y será asignado por los usuarios, cada usuario puede dar un solo voto de karma por comentario"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ver hilo de comentarios (Priority: P1)

Un usuario navega a una pregunta o a un curso y puede ver todos los comentarios
publicados en ese hilo, organizados con sus respuestas anidadas. Cada comentario
muestra su contenido, autor, fecha de publicación y puntaje de karma.

**Why this priority**: Sin visualización de comentarios no hay valor en el resto de la
funcionalidad. Es el punto de entrada de toda la experiencia de foro.

**Independent Test**: Se puede verificar completamente consultando los comentarios de
una pregunta existente y validando que aparecen con respuestas anidadas y karma.

**Acceptance Scenarios**:

1. **Given** una pregunta con comentarios y respuestas existentes, **When** un usuario
   consulta los comentarios de esa pregunta, **Then** recibe la lista de comentarios
   raíz con sus respuestas anidadas, autor, fecha y karma de cada uno.
2. **Given** un curso sin ningún comentario, **When** un usuario consulta sus
   comentarios, **Then** recibe una lista vacía sin error.
3. **Given** una pregunta con comentarios de segundo y tercer nivel de anidamiento,
   **When** un usuario consulta los comentarios, **Then** la jerarquía completa es
   devuelta con relaciones padre–hijo correctas.

---

### User Story 2 - Publicar comentario en un hilo (Priority: P2)

Un usuario autenticado puede publicar un comentario raíz en el hilo de una pregunta
o de un curso. Si el hilo no existe, el sistema lo crea automáticamente.

**Why this priority**: La creación de comentarios es la base de la interacción en foro.
Sin esto no hay contenido que ver ni sobre el que votar.

**Independent Test**: Se puede verificar publicando un comentario en una pregunta y
luego consultando el hilo para confirmar que aparece correctamente.

**Acceptance Scenarios**:

1. **Given** una pregunta existente y un usuario autenticado, **When** el usuario publica
   un comentario con contenido válido, **Then** el comentario queda registrado en el hilo
   de esa pregunta con karma inicial 0 y asociado al usuario.
2. **Given** un curso existente sin hilo previo, **When** un usuario publica el primer
   comentario, **Then** el sistema crea el hilo automáticamente y registra el comentario.
3. **Given** un usuario autenticado, **When** intenta publicar un comentario con contenido
   vacío, **Then** el sistema rechaza la operación con un mensaje de error claro.

---

### User Story 3 - Responder a un comentario (Priority: P3)

Un usuario autenticado puede responder directamente a un comentario existente,
creando un subhilo anidado. Las respuestas pueden a su vez recibir respuestas,
permitiendo conversaciones a múltiples niveles.

**Why this priority**: Las respuestas convierten la lista plana de comentarios en un
foro real. Sin ellas, la interacción es unidireccional.

**Independent Test**: Se puede verificar publicando una respuesta a un comentario
existente y consultando que aparece anidada bajo ese comentario.

**Acceptance Scenarios**:

1. **Given** un comentario existente en el hilo de una pregunta, **When** un usuario
   publica una respuesta indicando ese comentario como padre, **Then** la respuesta
   queda registrada con referencia al comentario padre y karma inicial 0.
2. **Given** una respuesta existente, **When** otro usuario responde a esa respuesta,
   **Then** se crea un tercer nivel de anidamiento correctamente vinculado.
3. **Given** un usuario autenticado, **When** intenta responder a un comentario que no
   existe, **Then** el sistema rechaza la operación con un mensaje de error claro.

---

### User Story 4 - Votar karma en un comentario (Priority: P4)

Un usuario autenticado puede emitir un voto de karma positivo (+1) o negativo (−1)
sobre cualquier comentario. Si ya votó anteriormente, su nuevo voto reemplaza al
anterior. Un usuario no puede votar en su propio comentario.

**Why this priority**: El karma diferencia los comentarios de calidad y es el mecanismo
de moderación descentralizada del foro. Sin votos, el karma siempre es 0 y pierde sentido.

**Independent Test**: Se puede verificar emitiendo un voto sobre un comentario y
consultando que el puntaje de karma del comentario cambió correctamente.

**Acceptance Scenarios**:

1. **Given** un comentario con karma 0 y un usuario autenticado que no es el autor,
   **When** el usuario emite un voto positivo, **Then** el karma del comentario es 1.
2. **Given** un comentario donde el usuario ya tiene un voto positivo, **When** el
   usuario emite un voto negativo, **Then** su voto anterior se reemplaza y el karma
   del comentario se recalcula.
3. **Given** un comentario donde el usuario ya tiene un voto, **When** el usuario
   retira su voto, **Then** el voto queda eliminado y el karma se recalcula.
4. **Given** el autor de un comentario, **When** intenta votar su propio comentario,
   **Then** el sistema rechaza la operación con un mensaje de error claro.
5. **Given** un usuario no autenticado, **When** intenta emitir un voto, **Then** el
   sistema rechaza la operación.

---

### Edge Cases

- ¿Qué pasa si se elimina la pregunta o curso al que pertenece un hilo?
  El hilo y sus comentarios quedan huérfanos; el sistema no los elimina en cascada
  (decisión pendiente de política de datos).
- ¿Qué ocurre si dos usuarios votan simultáneamente el mismo comentario?
  El sistema garantiza un solo registro de voto por usuario+comentario mediante
  restricción de unicidad en la persistencia.
- ¿Qué karma mínimo puede tener un comentario?
  No hay límite inferior; el karma puede ser negativo sin restricción.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema DEBE permitir consultar todos los comentarios de un hilo dado
  el tipo de entidad destino (QUESTION o COURSE) y su identificador, sin requerir
  autenticación. Los comentarios raíz DEBEN devolverse ordenados por fecha de creación
  descendente (más recientes primero).
- **FR-002**: Al consultar un hilo, el sistema DEBE devolver los comentarios raíz con
  sus respuestas directas (un nivel de profundidad). Los subárboles más profundos DEBEN
  poder consultarse independientemente proporcionando el `parentCommentId` como filtro.
- **FR-003**: Un usuario autenticado DEBE poder publicar un comentario raíz en el hilo
  de una pregunta o curso; el hilo se crea automáticamente si no existe.
- **FR-004**: Un usuario autenticado DEBE poder publicar una respuesta indicando el
  identificador del comentario padre.
- **FR-005**: El sistema DEBE rechazar comentarios con contenido vacío, en blanco o que
  superen los 2 000 caracteres.
- **FR-006**: Un usuario autenticado DEBE poder emitir un voto de karma (+1 o −1) sobre
  cualquier comentario que no sea propio.
- **FR-007**: El sistema DEBE garantizar que un usuario tiene como máximo un voto por
  comentario; un segundo voto reemplaza al primero.
- **FR-008**: Un usuario autenticado DEBE poder retirar su voto de karma sobre un
  comentario.
- **FR-009**: El sistema DEBE rechazar votos de un usuario sobre sus propios comentarios.
- **FR-010**: El karma de un comentario DEBE calcularse como la suma de todos los votos
  vigentes (+1 y −1).
- **FR-011**: Cada comentario DEBE exponer: identificador, contenido, `authorId`
  (userId UUID), `authorDisplayName` (nombre del autor capturado al momento de
  publicar), fecha de publicación, karma total, número de upvotes y número de
  downvotes, y el voto del usuario que consulta (si aplica).
- **FR-013**: Al publicar un comentario o respuesta, el usuario DEBE proveer su
  `displayName`; el sistema lo almacena como snapshot junto al comentario.
- **FR-012**: La asociación de un hilo con su entidad destino DEBE realizarse mediante
  una entidad intermedia (CommentThread) que almacena `targetType` y `targetId`, sin
  clave foránea directa a las tablas de pregunta o curso.

### Key Entities

- **CommentThread**: Agrupa los comentarios de una entidad destino. Atributos clave:
  tipo de entidad destino (`QUESTION`, `COURSE`) e identificador de la entidad destino.
  Garantiza un único hilo por combinación tipo+id.
- **Comment**: Comentario individual dentro de un hilo. Atributos: contenido,
  `authorId` (UUID del usuario), `authorDisplayName` (snapshot del nombre al
  publicar), hilo al que pertenece, comentario padre (opcional, para respuestas
  anidadas), fecha de creación, karma calculado.
- **KarmaVote**: Registro de un voto de karma. Atributos: usuario votante, comentario
  votado, valor del voto (+1 o −1). Restricción: un registro único por usuario+comentario.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un usuario puede leer los comentarios raíz de un hilo con sus respuestas
  directas en una sola consulta; subárboles adicionales se obtienen con una consulta
  por `parentCommentId`, sin requerir autenticación.
- **SC-002**: El 100 % de los intentos de votar dos veces el mismo comentario resultan
  en exactamente un voto vigente por usuario+comentario.
- **SC-003**: El karma de cualquier comentario refleja correctamente la suma de votos
  vigentes en tiempo real tras cada operación de voto o retiro de voto.
- **SC-004**: Los comentarios de preguntas y cursos pueden consultarse y crearse
  mediante la misma interfaz sin diferenciación de entidad destino por parte del cliente.
- **SC-005**: Ningún usuario puede votar su propio comentario; el 100 % de esos intentos
  es rechazado con un mensaje de error descriptivo.

## Clarifications

### Session 2026-05-02

- Q: ¿En qué orden deben devolverse los comentarios raíz de un hilo por defecto? → A: Más recientes primero (fecha de creación DESC).
- Q: ¿Pueden los usuarios no autenticados leer los comentarios de un hilo? → A: Sí, lectura pública; sin embargo, el autor se expone únicamente como `userId` — no se permite acceder al perfil del usuario desde esta feature.
- Q: ¿Cómo se cargan las respuestas anidadas al consultar un hilo? → A: Lazy por nivel — cada comentario incluye solo sus respuestas directas; subárboles más profundos se consultan aparte usando `parentCommentId`.
- Q: ¿Cuál es la longitud máxima del contenido de un comentario? → A: 2 000 caracteres.
- Q: ¿Cómo debe identificarse el autor de un comentario en la respuesta de la API? → A: El comentario referencia al autor por `userId` y almacena un `authorDisplayName` como snapshot al momento de publicar, para visualización; no se crea una entidad User separada.

## Assumptions

- Los usuarios están identificados en el sistema por un `userId` (UUID). No se define
  un nuevo mecanismo de autenticación: el sistema existente se reutiliza.
- El `authorDisplayName` es un snapshot: se captura al publicar y no cambia aunque el
  usuario modifique su nombre en el futuro. No se introduce una entidad User separada.
- Los comentarios no son editables en v1; una vez publicado, el contenido es inmutable.
- Los comentarios no pueden ser eliminados por el autor en v1; la moderación queda
  fuera del alcance de esta especificación.
- Las respuestas se anidan sin límite de profundidad usando `parentCommentId` como
  autoreferencia. La carga es lazy: cada consulta devuelve un nivel; niveles más
  profundos se obtienen consultando por `parentCommentId`.
- Un usuario puede reemplazar su voto (cambiar de +1 a −1 o viceversa) pero no puede
  tener dos votos simultáneos en el mismo comentario.
- La visualización de comentarios no requiere paginación en v1; se devuelven todos los
  comentarios del hilo. Paginación es una mejora futura.
- El soporte móvil y cualquier interfaz de usuario visual están fuera del alcance;
  la funcionalidad se expone como API (GraphQL).
- La entidad intermedia `CommentThread` garantiza que el mismo sistema de comentarios
  puede extenderse a nuevas entidades del dominio en el futuro sin cambios de esquema.
