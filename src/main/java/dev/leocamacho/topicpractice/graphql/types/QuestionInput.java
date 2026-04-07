package dev.leocamacho.topicpractice.graphql.types;

import dev.leocamacho.topicpractice.jpa.entities.QuestionType;

import java.util.List;
import java.util.UUID;

public record QuestionInput(String content, QuestionType type, UUID topicId,
                             List<OptionInput> options) {}
