package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.SearchQuery;
import dev.leocamacho.topicpractice.jpa.repositories.CourseRepository;
import dev.leocamacho.topicpractice.jpa.repositories.TopicRepository;
import dev.leocamacho.topicpractice.models.SearchResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

// GRAPHQL FEATURE: searchCourseOrTopic — busca en cursos y tópicos por nombre/descripción
@Component
public class SearchQueryImpl implements SearchQuery {

    private final CourseRepository courseRepository;
    private final TopicRepository topicRepository;

    public SearchQueryImpl(CourseRepository courseRepository,
                           TopicRepository topicRepository) {
        this.courseRepository = courseRepository;
        this.topicRepository = topicRepository;
    }

    @Override
    public Result query(String term) {
        var results = new ArrayList<SearchResult>();

        courseRepository
                .findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(term, term)
                .stream()
                .map(SearchResult.CourseResult::new)
                .forEach(results::add);

        topicRepository
                .findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(term, term)
                .stream()
                .map(SearchResult.TopicResult::new)
                .forEach(results::add);

        return new Result.Success(results);
    }
}
