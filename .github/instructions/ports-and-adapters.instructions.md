---
applyTo: "src/main/java/**/handlers/ports/**/*.java,src/main/java/**/messaging/**/*.java,src/main/java/**/infrastructure/**/*.java"
---

# Puertos y Adaptadores — lineamientos para componentes externos

Este proyecto implementa arquitectura hexagonal. La regla fundamental es:

> **Los handlers solo conocen abstracciones (interfaces). Nunca dependen de una
> implementación concreta de infraestructura.**

Los repositorios JPA ya siguen este principio porque Spring Data expone interfaces. Cualquier otro componente externo (Kafka, email, HTTP, S3, etc.) debe seguir el mismo patrón.

---

## Vocabulario

| Término                       | Definición                                                                                                                   |
|-------------------------------|------------------------------------------------------------------------------------------------------------------------------|
| **Puerto de salida** (`Port`) | Interfaz definida en `handlers/ports/` que abstrae una operación de infraestructura que el handler necesita                  |
| **Adaptador de salida**       | Implementación concreta del puerto. Vive en `messaging/producers/`, `infrastructure/`, etc.                                  |
| **Adaptador de entrada**      | Componente que recibe eventos del exterior (Kafka consumer, webhook) y delega en handlers. Equivalente a un resolver GraphQL |

---

## Puertos de salida — cómo abstraer infraestructura externa

### 1. Definir la interfaz del puerto en `handlers/ports/`

La interfaz vive en la capa de handlers porque **el handler define qué necesita
**, no cómo se implementa. Solo expone lo que el handler realmente usa:

```java
// handlers/ports/TopicProgressEventPort.java
public interface TopicProgressEventPort {

    void publish(TopicProgressUpdatedEvent event);

    // Tipos de datos del puerto — records simples, sin dependencias de infraestructura
    record TopicProgressUpdatedEvent(
            java.util.UUID userId,
            java.util.UUID topicId,
            int masteryScore,
            String masteryLevel
    ) {
    }
}
```

**Reglas del puerto:**

- La interfaz va en `handlers/ports/` — nunca en `messaging/` ni `infrastructure/`
- Los tipos de datos del evento son `record` anidados dentro del puerto
- Sin anotaciones de infraestructura (`@KafkaListener`, `@Value`, etc.) en la interfaz
- El nombre sigue el patrón `<Dominio><Propósito>Port`

### 2. Inyectar el puerto en el handler como cualquier otra dependencia

```java
// handlers/commands/impl/RecalculateProgressHandlerImpl.java
@Component
public class RecalculateProgressHandlerImpl implements RecalculateProgressHandler {

    private final TopicProgressRepository progressRepository;
    private final TopicProgressEventPort eventPort;      // ← interfaz, nunca la impl concreta

    public RecalculateProgressHandlerImpl(TopicProgressRepository progressRepository,
                                          TopicProgressEventPort eventPort) {
        this.progressRepository = progressRepository;
        this.eventPort = eventPort;
    }

    @Override
    public Result handle(Command command) {
        // ... lógica de negocio ...

        // publicar evento a través del puerto — el handler no sabe si es Kafka, SQS o HTTP
        eventPort.publish(new TopicProgressEventPort.TopicProgressUpdatedEvent(
                saved.getUser().getId(),
                saved.getTopic().getId(),
                saved.getMasteryScore(),
                saved.getMasteryLevel().name()
        ));

        return new Result.Success(saved);
    }
}
```

### 3. Implementar el adaptador de salida

La implementación concreta vive **fuera** de `handlers/`, en `messaging/producers/` o `infrastructure/`:

```java
// messaging/producers/KafkaTopicProgressPublisher.java
@Component                                                  // ← @Component o @Service
public class KafkaTopicProgressPublisher implements TopicProgressEventPort {

    private final KafkaTemplate<String, TopicProgressUpdatedEvent> kafkaTemplate;

    @Value("${app.kafka.topics.topic-progress}")
    private String topic;

    public KafkaTopicProgressPublisher(KafkaTemplate<String, TopicProgressUpdatedEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public void publish(TopicProgressUpdatedEvent event) {
        kafkaTemplate.send(topic, event.userId().toString(), event);
    }
}
```

**Reglas del adaptador de salida:**

- `@Component` (o `@Service`) — Spring lo inyecta donde se necesite la interfaz
- `implements <NombrePuerto>` — el único método público es el del contrato del puerto
- Las dependencias de infraestructura (`KafkaTemplate`, `RestTemplate`, `JavaMailSender`)
  solo existen en esta clase, nunca en la interfaz ni en el handler
- Configuración vía `@Value` o `@ConfigurationProperties` — nunca hardcodeada

---

## Adaptadores de entrada — consumir eventos externos

Los adaptadores de entrada (Kafka consumers, webhooks, cron jobs) son el **equivalente a los resolvers GraphQL
** para eventos externos. Su única responsabilidad es:

1. Recibir el evento y deserializarlo
2. Construir el `Command` o invocar el `Query` correspondiente
3. Hacer `switch` exhaustivo sobre el `Result`
4. Manejar los errores en esta capa (DLQ, log, reintento)

```java
// messaging/consumers/AnswerSyncConsumer.java
@Component
public class AnswerSyncConsumer {

    private static final Logger log = LoggerFactory.getLogger(AnswerSyncConsumer.class);

    private final AnswerQuestionHandler answerQuestionHandler;  // ← interfaz, nunca la impl

    public AnswerSyncConsumer(AnswerQuestionHandler answerQuestionHandler) {
        this.answerQuestionHandler = answerQuestionHandler;
    }

    @KafkaListener(topics = "${app.kafka.topics.answer-sync}", groupId = "${app.kafka.group-id}")
    public void onMessage(AnswerSyncEvent event, Acknowledgment ack) {
        try {
            var command = new AnswerQuestionHandler.Command(
                    event.userId(),
                    event.questionId(),
                    event.selectedOptionId()
            );

            switch (answerQuestionHandler.handle(command)) {
                case AnswerQuestionHandler.Result.Success s ->
                        log.info("Respuesta procesada: answerId={}", s.answer().getId());

                case AnswerQuestionHandler.Result.UserNotFound ignored ->
                        log.warn("Usuario no encontrado: userId={}", event.userId());
                // no relanzar — el usuario puede haber sido eliminado

                case AnswerQuestionHandler.Result.QuestionNotFound ignored,
                     AnswerQuestionHandler.Result.InvalidOption ignored ->
                        sendToDlq(event, "Datos de referencia no encontrados");
            }

            ack.acknowledge();

        } catch (Exception e) {
            log.error("Error inesperado procesando mensaje: {}", event, e);
            sendToDlq(event, e.getMessage());
            ack.acknowledge();    // acknowledge siempre para evitar reenvío infinito
        }
    }

    private void sendToDlq(AnswerSyncEvent event, String reason) {
        // enviar a Dead Letter Queue para análisis posterior
        log.error("Mensaje enviado a DLQ: reason={}, event={}", reason, event);
    }
}
```

**Reglas del adaptador de entrada:**

- Inyectar **solo interfaces** de handlers — nunca implementaciones concretas
- `switch` **exhaustivo** sobre el `Result` — el compilador garantiza que se cubren todos los casos
- Manejar excepciones **en esta capa**: loguear, enviar a DLQ, reintentar o ignorar según el caso
- Nunca relanzar `BaseException` — en mensajería no hay un `@ControllerAdvice` que la capture
- Hacer `ack.acknowledge()` en el bloque `catch` para evitar reprocessing infinito
- Un consumer = un handler (o una familia cohesiva). No inyectar múltiples handlers no relacionados

---

## Estructura de paquetes resultante

```
handlers/
├── commands/
│   ├── AnswerQuestionHandler.java
│   └── impl/
│       └── AnswerQuestionHandlerImpl.java
├── queries/
└── ports/                              ← interfaces de puertos de salida
    └── TopicProgressEventPort.java

messaging/                              ← adaptadores de mensajería
├── consumers/                          ← adaptadores de entrada
│   └── AnswerSyncConsumer.java
└── producers/                          ← implementaciones de puertos de salida
    └── KafkaTopicProgressPublisher.java

graphql/
└── resolvers/                          ← adaptadores de entrada (GraphQL)
    └── CourseResolver.java
```

La dirección de dependencias se preserva:

```
messaging/consumers/  →  handlers/          (igual que graphql/resolvers/)
handlers/             →  handlers/ports/    (el handler define su contrato de salida)
messaging/producers/  implements handlers/ports/
jpa/                  no conoce handlers/ ni messaging/
```

---

## Otros tipos de adaptadores de salida

El mismo patrón aplica para cualquier dependencia externa:

### Email

```java
// handlers/ports/NotificationPort.java
public interface NotificationPort {
    void sendWelcome(WelcomeNotification notification);

    record WelcomeNotification(String recipientEmail, String userName) {
    }
}

// infrastructure/email/SmtpNotificationAdapter.java
@Component
public class SmtpNotificationAdapter implements NotificationPort {
    private final JavaMailSender mailSender;
    // ...
}
```

### HTTP externo (API terceros)

```java
// handlers/ports/CertificationPort.java
public interface CertificationPort {
    CertificateResult issueCertificate(UUID userId, String courseName);

    record CertificateResult(String certificateUrl) {
    }
}

// infrastructure/http/ExternalCertificationAdapter.java
@Component
public class ExternalCertificationAdapter implements CertificationPort {
    private final RestClient restClient;
    // ...
}
```

---

## Checklist para agregar un componente externo

```
Puerto de salida (handlers/ports/):
  □ Interfaz con nombre <Dominio><Propósito>Port
  □ Un método por operación que el handler necesita
  □ Tipos de datos como records anidados — sin dependencias de infraestructura
  □ Sin anotaciones de framework en la interfaz

Adaptador de salida (messaging/producers/ o infrastructure/):
  □ @Component que implements <NombrePuerto>
  □ Dependencias de infraestructura solo en esta clase
  □ Configuración vía @Value o @ConfigurationProperties

Handler que usa el puerto:
  □ Inyectar la interfaz por constructor, nunca la implementación concreta
  □ El puerto se trata igual que un repositorio JPA

Adaptador de entrada (messaging/consumers/):
  □ @Component con @KafkaListener (u otra anotación de entrada)
  □ Inyectar solo interfaces de handlers por constructor
  □ switch exhaustivo sobre el Result
  □ Manejo explícito de cada caso de error (log, DLQ, ignorar con razón)
  □ try/catch general con ack.acknowledge() en el catch
  □ Nunca relanzar BaseException
```

---

## Antipatrones

```java
// ❌ Handler con dependencia directa de infraestructura
@Component
public class RecalculateProgressHandlerImpl implements RecalculateProgressHandler {
    private final KafkaTemplate<String, ?> kafkaTemplate; // PROHIBIDO — usar el puerto
}

// ❌ Puerto con anotaciones de framework
public interface TopicProgressEventPort {
    @KafkaListener(topics = "...")
        // PROHIBIDO — la interfaz no conoce la tecnología
    void onEvent(Event e);
}

// ❌ Consumer que inyecta implementación concreta
@Component
public class AnswerSyncConsumer {
    private final AnswerQuestionHandlerImpl handler; // PROHIBIDO — inyectar la interfaz
}

// ❌ Consumer que relanza BaseException
case
AnswerQuestionHandler.Result.NotFound ignored ->
        throw BaseException.

builder().

code(ErrorCode.USER_NOT_FOUND).

build(); // PROHIBIDO en consumers

// ❌ Consumer con lógica de negocio
@KafkaListener(topics = "answers")
public void onMessage(AnswerSyncEvent event) {
    if (event.score() > 70) { /* lógica de negocio */ } // PROHIBIDO — va en el handler
}

// ❌ Puerto definido fuera de la capa handlers
// messaging/ports/TopicProgressEventPort.java  // PROHIBIDO — debe estar en handlers/ports/
```
