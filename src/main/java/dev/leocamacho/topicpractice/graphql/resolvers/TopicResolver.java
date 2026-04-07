package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.graphql.types.TopicInput;
import dev.leocamacho.topicpractice.handlers.commands.CreateTopicHandler;
import dev.leocamacho.topicpractice.handlers.queries.GetQuestionsByTopicQuery;
import dev.leocamacho.topicpractice.handlers.queries.GetTopicsByCourseQuery;
import dev.leocamacho.topicpractice.jpa.entities.CourseEntity;
import dev.leocamacho.topicpractice.jpa.entities.QuestionEntity;
import dev.leocamacho.topicpractice.jpa.entities.TopicEntity;
import dev.leocamacho.topicpractice.models.BaseException;
import dev.leocamacho.topicpractice.models.ErrorCode;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.UUID;

// ARQUITECTURA: Adaptador de entrada — traduce GraphQL a handlers, nunca contiene lógica
@Controller
public class TopicResolver {

    private final GetTopicsByCourseQuery getTopicsByCourseQuery;
    private final GetQuestionsByTopicQuery getQuestionsByTopicQuery;
    private final CreateTopicHandler createTopicHandler;

    public TopicResolver(GetTopicsByCourseQuery getTopicsByCourseQuery,
                         GetQuestionsByTopicQuery getQuestionsByTopicQuery,
                         CreateTopicHandler createTopicHandler) {
        this.getTopicsByCourseQuery = getTopicsByCourseQuery;
        this.getQuestionsByTopicQuery = getQuestionsByTopicQuery;
        this.createTopicHandler = createTopicHandler;
    }

    // GRAPHQL FEATURE: getTopicsByCourse
    @QueryMapping
    public List<TopicEntity> getTopicsByCourse(@Argument UUID courseId) {
        return switch (getTopicsByCourseQuery.query(courseId)) {
            case GetTopicsByCourseQuery.Result.Success s -> s.topics();
            case GetTopicsByCourseQuery.Result.CourseNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.COURSE_NOT_FOUND).build();
        };
    }

    // GRAPHQL FEATURE: Course.topics — resolver de campo anidado
    @SchemaMapping(typeName = "Course", field = "topics")
    public List<TopicEntity> topics(CourseEntity course) {
        return switch (getTopicsByCourseQuery.query(course.getId())) {
            case GetTopicsByCourseQuery.Result.Success s -> s.topics();
            case GetTopicsByCourseQuery.Result.CourseNotFound ignored -> List.of();
        };
    }

    // GRAPHQL FEATURE: Topic.questions — resolver de campo anidado (sin paginación)
    @SchemaMapping(typeName = "Topic", field = "questions")
    public List<QuestionEntity> questions(TopicEntity topic) {
        var params = new GetQuestionsByTopicQuery.Params(topic.getId(), Integer.MAX_VALUE, null);
        return switch (getQuestionsByTopicQuery.query(params)) {
            case GetQuestionsByTopicQuery.Result.Success s -> s.questions();
            case GetQuestionsByTopicQuery.Result.TopicNotFound ignored -> List.of();
        };
    }

    // GRAPHQL FEATURE: createTopic
    @MutationMapping
    public TopicEntity createTopic(@Argument TopicInput input) {
        var command = new CreateTopicHandler.Command(input.name(), input.description(), input.courseId());
        return switch (createTopicHandler.handle(command)) {
            case CreateTopicHandler.Result.Success s -> s.topic();
            case CreateTopicHandler.Result.CourseNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.COURSE_NOT_FOUND).build();
        };
    }
}
