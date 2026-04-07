package dev.leocamacho.topicpractice.graphql.types;

import java.util.List;

// GRAPHQL FEATURE: paginación cursor-based — tipo de conexión estilo Relay
public record QuestionConnection(List<QuestionEdge> edges, PageInfo pageInfo) {}
