package dev.leocamacho.topicpractice.handlers.queries;

import dev.leocamacho.topicpractice.jpa.entities.CourseEntity;

import java.util.List;

// ARQUITECTURA: Handler de query — interfaz con Result sealed y contrato query()
public interface GetCoursesQuery {

    sealed interface Result {
        record Success(List<CourseEntity> courses) implements Result {}
    }

    Result query();
}
