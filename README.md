# topic-practice-system

Sistema pedagógico de evaluación por tópicos. Combina arquitectura hexagonal con CQRS
(patrón Handler) y GraphQL como capa de presentación.

## Inicio rápido

```bash
# 1. Levantar PostgreSQL
docker compose up -d

# 2. Ejecutar con datos de prueba
./gradlew bootRun --args='--spring.profiles.active=local'

# 3. Abrir GraphiQL
# http://localhost:8080/graphiql
```

## Arquitectura

```
GraphQL Request
      │
      ▼
┌─────────────────────────────────────────────────────┐
│  graphql/resolvers/  ←── Adaptadores de ENTRADA     │
│  (@Controller, @QueryMapping, @MutationMapping)     │
│  - Recibe args GraphQL                              │
│  - Construye Command/Params                         │
│  - Llama al handler                                 │
│  - Resuelve Result con switch expression            │
│  - Ante error: lanza BaseException                  │
└──────────────┬──────────────────────────────────────┘
               │  depende de
               ▼
┌─────────────────────────────────────────────────────┐
│  handlers/commands/   &   handlers/queries/         │
│  - Interfaz con Command record + Result sealed      │
│  - impl/ tiene UN solo método público               │
│  - Orquesta repositorios JPA                        │
│  - Emite eventos via Sinks (suscripciones)          │
└──────────────┬──────────────────────────────────────┘
               │  depende de
               ▼
┌─────────────────────────────────────────────────────┐
│  jpa/entities/   &   jpa/repositories/              │
│  - Entidades mutables con @UuidGenerator             │
│  - Repositorios Spring Data                         │
└─────────────────────────────────────────────────────┘
```

## Features GraphQL

| Feature                     | Tipo         | Resolver                  | Handler                        |
|-----------------------------|--------------|---------------------------|--------------------------------|
| `getCourses`                | Query        | `CourseResolver`          | `GetCoursesQuery`              |
| `getCourse(id)`             | Query        | `CourseResolver`          | `GetCourseQuery`               |
| `getTopicsByCourse`         | Query        | `TopicResolver`           | `GetTopicsByCourseQuery`       |
| `getQuestionsByTopic`       | Query        | `QuestionResolver`        | `GetQuestionsByTopicQuery`     |
| `getWeakTopics(userId)`     | Query        | `TopicProgressResolver`   | `GetWeakTopicsQuery`           |
| `searchCourseOrTopic(term)` | Query        | `SearchResolver`          | `SearchQuery`                  |
| `createCourse`              | Mutation     | `CourseResolver`          | `CreateCourseHandler`          |
| `createTopic`               | Mutation     | `TopicResolver`           | `CreateTopicHandler`           |
| `createQuestion`            | Mutation     | `QuestionResolver`        | `CreateQuestionHandler`        |
| `answerQuestion`            | Mutation     | `UserAnswerResolver`      | `AnswerQuestionHandler`        |
| `topicProgressUpdated`      | Subscription | `TopicProgressResolver`   | `RecalculateProgressHandler`   |

## Handlers — Commands y Results

| Handler                     | Command                                        | Result cases                                                   |
|-----------------------------|------------------------------------------------|----------------------------------------------------------------|
| `CreateCourseHandler`       | `name, description`                            | `Success(course)`, `NameAlreadyExists`                         |
| `CreateTopicHandler`        | `name, description, courseId`                  | `Success(topic)`, `CourseNotFound`                             |
| `CreateQuestionHandler`     | `content, type, topicId, options`              | `Success(question)`, `TopicNotFound`, `NoCorrectOption`        |
| `AnswerQuestionHandler`     | `userId, questionId, selectedOptionId`         | `Success(answer, progress)`, `UserNotFound`, `QuestionNotFound`, `InvalidOption` |
| `RecalculateProgressHandler`| `userId, topicId`                              | `Success(progress)` — handler interno                          |

## Ejemplos de queries para GraphiQL

### 1. Listar todos los cursos
```graphql
query {
  getCourses {
    id
    name
    description
  }
}
```

### 2. Obtener curso con sus tópicos
```graphql
query {
  getCourse(id: "REPLACE_WITH_UUID") {
    name
    topics {
      id
      name
    }
  }
}
```

### 3. Tópicos de un curso
```graphql
query {
  getTopicsByCourse(courseId: "REPLACE_WITH_UUID") {
    id
    name
    description
  }
}
```

### 4. Preguntas con paginación cursor-based
```graphql
query {
  getQuestionsByTopic(topicId: "REPLACE_WITH_UUID", first: 3) {
    edges {
      cursor
      node {
        content
        type
      }
    }
    pageInfo {
      hasNextPage
      endCursor
    }
  }
}
```

### 5. Segunda página con cursor
```graphql
query {
  getQuestionsByTopic(topicId: "REPLACE_WITH_UUID", first: 3, after: "CURSOR_FROM_PREV") {
    edges {
      node { content }
    }
    pageInfo { hasNextPage }
  }
}
```

### 6. Crear curso
```graphql
mutation {
  createCourse(input: { name: "Docker & Kubernetes", description: "Contenedores en producción" }) {
    id
    name
  }
}
```

### 7. Crear pregunta con opciones
```graphql
mutation {
  createQuestion(input: {
    content: "¿Cuál es el servicio de identidad de AWS?"
    type: MULTIPLE_CHOICE
    topicId: "REPLACE_WITH_UUID"
    options: [
      { content: "IAM", isCorrect: true }
      { content: "S3", isCorrect: false }
      { content: "EC2", isCorrect: false }
      { content: "VPC", isCorrect: false }
    ]
  }) {
    id
    content
  }
}
```

### 8. Responder una pregunta
```graphql
mutation {
  answerQuestion(input: {
    userId: "REPLACE_WITH_UUID"
    questionId: "REPLACE_WITH_UUID"
    selectedOptionId: "REPLACE_WITH_UUID"
  }) {
    id
    isCorrect
    answeredAt
  }
}
```

### 9. Tópicos débiles de un usuario
```graphql
query {
  getWeakTopics(userId: "REPLACE_WITH_UUID") {
    topic { name }
    masteryScore
    masteryLevel
    correctAnswers
    totalAnswers
  }
}
```

### 10. Búsqueda de cursos y tópicos (Union type)
```graphql
query {
  searchCourseOrTopic(term: "AWS") {
    ... on Course {
      id
      name
      description
    }
    ... on Topic {
      id
      name
    }
  }
}
```

### Suscripción WebSocket
```graphql
subscription {
  topicProgressUpdated(userId: "REPLACE_WITH_UUID", topicId: "REPLACE_WITH_UUID") {
    masteryScore
    masteryLevel
    correctAnswers
    totalAnswers
  }
}
```
