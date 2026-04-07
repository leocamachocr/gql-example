package dev.leocamacho.topicpractice.graphql.types;

import java.util.UUID;

public record TopicInput(String name, String description, UUID courseId) {}
