package dev.leocamacho.topicpractice.graphql.types;

import dev.leocamacho.topicpractice.jpa.entities.QuestionEntity;

// GRAPHQL FEATURE: paginación cursor-based — nodo con cursor opaco
public record QuestionEdge(QuestionEntity node, String cursor) {}
