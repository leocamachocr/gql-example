package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.graphql.types.CourseInput;
import dev.leocamacho.topicpractice.handlers.commands.CreateCourseHandler;
import dev.leocamacho.topicpractice.handlers.queries.GetCourseQuery;
import dev.leocamacho.topicpractice.handlers.queries.GetCoursesQuery;
import dev.leocamacho.topicpractice.jpa.entities.CourseEntity;
import dev.leocamacho.topicpractice.models.BaseException;
import dev.leocamacho.topicpractice.models.ErrorCode;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.UUID;

// ARQUITECTURA: Adaptador de entrada — traduce GraphQL a handlers, nunca contiene lógica
@Controller
public class CourseResolver {

    private final GetCoursesQuery getCoursesQuery;
    private final GetCourseQuery getCourseQuery;
    private final CreateCourseHandler createCourseHandler;

    public CourseResolver(GetCoursesQuery getCoursesQuery,
                          GetCourseQuery getCourseQuery,
                          CreateCourseHandler createCourseHandler) {
        this.getCoursesQuery = getCoursesQuery;
        this.getCourseQuery = getCourseQuery;
        this.createCourseHandler = createCourseHandler;
    }

    // GRAPHQL FEATURE: getCourses
    @QueryMapping
    public List<CourseEntity> getCourses() {
        return switch (getCoursesQuery.query()) {
            case GetCoursesQuery.Result.Success s -> s.courses();
        };
    }

    // GRAPHQL FEATURE: getCourse
    @QueryMapping
    public CourseEntity getCourse(@Argument UUID id) {
        return switch (getCourseQuery.query(id)) {
            case GetCourseQuery.Result.Success s -> s.course();
            case GetCourseQuery.Result.NotFound ignored ->
                throw BaseException.builder().code(ErrorCode.COURSE_NOT_FOUND).build();
        };
    }

    // GRAPHQL FEATURE: createCourse
    @MutationMapping
    public CourseEntity createCourse(@Argument CourseInput input) {
        var command = new CreateCourseHandler.Command(input.name(), input.description());
        return switch (createCourseHandler.handle(command)) {
            case CreateCourseHandler.Result.Success s -> s.course();
            case CreateCourseHandler.Result.NameAlreadyExists ignored ->
                throw BaseException.builder().code(ErrorCode.NAME_ALREADY_EXISTS).build();
        };
    }
}
