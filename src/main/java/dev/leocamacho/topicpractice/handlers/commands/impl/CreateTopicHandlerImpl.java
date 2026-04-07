package dev.leocamacho.topicpractice.handlers.commands.impl;

import dev.leocamacho.topicpractice.handlers.commands.CreateTopicHandler;
import dev.leocamacho.topicpractice.jpa.entities.TopicEntity;
import dev.leocamacho.topicpractice.jpa.repositories.CourseRepository;
import dev.leocamacho.topicpractice.jpa.repositories.TopicRepository;
import org.springframework.stereotype.Component;

// ARQUITECTURA: Implementación con un único método público
@Component
public class CreateTopicHandlerImpl implements CreateTopicHandler {

    private final TopicRepository topicRepository;
    private final CourseRepository courseRepository;

    public CreateTopicHandlerImpl(TopicRepository topicRepository,
                                  CourseRepository courseRepository) {
        this.topicRepository = topicRepository;
        this.courseRepository = courseRepository;
    }

    @Override
    public Result handle(Command command) {
        var course = courseRepository.findById(command.courseId());
        if (course.isEmpty()) return new Result.CourseNotFound();

        var topic = new TopicEntity();
        topic.setName(command.name());
        topic.setDescription(command.description());
        topic.setCourse(course.get());

        return new Result.Success(topicRepository.save(topic));
    }
}
