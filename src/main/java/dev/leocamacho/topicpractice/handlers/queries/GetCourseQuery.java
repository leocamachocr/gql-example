package dev.leocamacho.topicpractice.handlers.queries;

import dev.leocamacho.topicpractice.jpa.entities.CourseEntity;

import java.util.UUID;

// ARQUITECTURA: Handler de query — interfaz con Result sealed y contrato query()
public interface GetCourseQuery {

    sealed interface Result {
        record Success(CourseEntity course) implements Result {}
        record NotFound() implements Result {}
    }

    Result query(UUID id);
}
