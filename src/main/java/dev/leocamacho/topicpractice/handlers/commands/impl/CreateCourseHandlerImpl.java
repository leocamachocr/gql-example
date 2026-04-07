package dev.leocamacho.topicpractice.handlers.commands.impl;

import dev.leocamacho.topicpractice.handlers.commands.CreateCourseHandler;
import dev.leocamacho.topicpractice.jpa.entities.CourseEntity;
import dev.leocamacho.topicpractice.jpa.repositories.CourseRepository;
import org.springframework.stereotype.Component;

// ARQUITECTURA: Implementación con un único método público
@Component
public class CreateCourseHandlerImpl implements CreateCourseHandler {

    private final CourseRepository courseRepository;

    public CreateCourseHandlerImpl(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Override
    public Result handle(Command command) {
        if (courseRepository.existsByName(command.name())) {
            return new Result.NameAlreadyExists();
        }

        var course = new CourseEntity();
        course.setName(command.name());
        course.setDescription(command.description());

        return new Result.Success(courseRepository.save(course));
    }
}
