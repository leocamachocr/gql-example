package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.GetCoursesQuery;
import dev.leocamacho.topicpractice.jpa.repositories.CourseRepository;
import org.springframework.stereotype.Component;

@Component
public class GetCoursesQueryImpl implements GetCoursesQuery {

    private final CourseRepository courseRepository;

    public GetCoursesQueryImpl(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Override
    public Result query() {
        return new Result.Success(courseRepository.findAll());
    }
}
