package dev.leocamacho.topicpractice.handlers.queries.impl;

import dev.leocamacho.topicpractice.handlers.queries.GetTopicsByCourseQuery;
import dev.leocamacho.topicpractice.jpa.repositories.CourseRepository;
import dev.leocamacho.topicpractice.jpa.repositories.TopicRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class GetTopicsByCourseQueryImpl implements GetTopicsByCourseQuery {

    private final TopicRepository topicRepository;
    private final CourseRepository courseRepository;

    public GetTopicsByCourseQueryImpl(TopicRepository topicRepository,
                                      CourseRepository courseRepository) {
        this.topicRepository = topicRepository;
        this.courseRepository = courseRepository;
    }

    @Override
    public Result query(UUID courseId) {
        if (!courseRepository.existsById(courseId)) return new Result.CourseNotFound();
        return new Result.Success(topicRepository.findByCourseId(courseId));
    }
}
