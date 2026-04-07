package dev.leocamacho.topicpractice.graphql.types;

import java.util.UUID;

public record AnswerInput(UUID userId, UUID questionId, UUID selectedOptionId) {}
