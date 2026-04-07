package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.handlers.queries.SearchQuery;
import dev.leocamacho.topicpractice.jpa.entities.CourseEntity;
import dev.leocamacho.topicpractice.jpa.entities.TopicEntity;
import dev.leocamacho.topicpractice.models.SearchResult;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

// ARQUITECTURA: Adaptador de entrada — resuelve Union type GraphQL con switch expression
@Controller
public class SearchResolver {

    private final SearchQuery searchQuery;

    public SearchResolver(SearchQuery searchQuery) {
        this.searchQuery = searchQuery;
    }

    // GRAPHQL FEATURE: searchCourseOrTopic — retorna Union type Course | Topic
    @QueryMapping
    public List<Object> searchCourseOrTopic(@Argument String term) {
        return switch (searchQuery.query(term)) {
            case SearchQuery.Result.Success s -> s.results().stream()
                    .map(this::unwrap)
                    .toList();
        };
    }

    // extrae la entidad concreta para que Spring GraphQL resuelva el __typename correcto
    private Object unwrap(SearchResult result) {
        return switch (result) {
            case SearchResult.CourseResult cr -> cr.course();
            case SearchResult.TopicResult tr  -> tr.topic();
        };
    }
}
