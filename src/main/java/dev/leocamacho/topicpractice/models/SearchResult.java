package dev.leocamacho.topicpractice.models;

import dev.leocamacho.topicpractice.jpa.entities.CourseEntity;
import dev.leocamacho.topicpractice.jpa.entities.TopicEntity;

// ARQUITECTURA: Sealed interface para Union type GraphQL — el resolver usa switch expression
// para determinar el tipo concreto y Spring GraphQL resuelve el __typename automáticamente
public sealed interface SearchResult permits CourseResult, TopicResult {

    record CourseResult(CourseEntity course) implements SearchResult {}

    record TopicResult(TopicEntity topic) implements SearchResult {}
}
