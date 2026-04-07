package dev.leocamacho.topicpractice.graphql.types;

// GRAPHQL FEATURE: paginación cursor-based — representa metadatos de página
public record PageInfo(boolean hasNextPage, String endCursor) {}
