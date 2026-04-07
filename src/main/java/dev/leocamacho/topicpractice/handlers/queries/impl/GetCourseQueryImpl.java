package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.GetCourseQuery;
import dev.leocamacho.topicpractice.jpa.repositories.CourseRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class GetCourseQueryImpl implements GetCourseQuery {

    private final CourseRepository courseRepository;

    public GetCourseQueryImpl(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Override
    public Result query(UUID id) {
        return courseRepository.findById(id)
                .map(Result.Success::new)
                .map(s -> (Result) s)
                .orElse(new Result.NotFound());
    }
}
