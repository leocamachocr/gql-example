package dev.leocamacho.topicpractice.handlers.queries;

import dev.leocamacho.topicpractice.models.SearchResult;

import java.util.List;

// ARQUITECTURA: Handler de query para Union type GraphQL — devuelve SearchResult sealed
public interface SearchQuery {

    sealed interface Result {
        record Success(List<SearchResult> results) implements Result {}
    }

    Result query(String term);
}
