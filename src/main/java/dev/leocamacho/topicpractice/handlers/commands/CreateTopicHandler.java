package dev.leocamacho.topicpractice.handlers.commands;

import dev.leocamacho.topicpractice.jpa.entities.TopicEntity;

import java.util.UUID;

// ARQUITECTURA: Handler de comando — interfaz con Command, Result sealed y contrato handle()
public interface CreateTopicHandler {

    record Command(String name, String description, UUID courseId) {}

    sealed interface Result {
        record Success(TopicEntity topic) implements Result {}
        record CourseNotFound() implements Result {}
    }

    Result handle(Command command);
}
