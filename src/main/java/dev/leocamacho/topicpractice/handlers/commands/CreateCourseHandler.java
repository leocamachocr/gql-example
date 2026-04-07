package dev.leocamacho.topicpractice.handlers.commands;

import dev.leocamacho.topicpractice.jpa.entities.CourseEntity;

// ARQUITECTURA: Handler de comando — interfaz con Command, Result sealed y contrato handle()
public interface CreateCourseHandler {

    record Command(String name, String description) {}

    sealed interface Result {
        record Success(CourseEntity course) implements Result {}
        record NameAlreadyExists() implements Result {}
    }

    Result handle(Command command);
}
