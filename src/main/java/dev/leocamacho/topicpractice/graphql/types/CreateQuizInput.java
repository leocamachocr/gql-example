package dev.leocamacho.topicpractice.graphql.types;

import java.util.UUID;

public record CreateQuizInput(UUID courseId, UUID topicId, Integer questionCount) {}
