package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.graphql.types.CreateQuizInput;
import dev.leocamacho.topicpractice.handlers.commands.CreateQuizHandler;
import dev.leocamacho.topicpractice.handlers.queries.GetQuizQuestionsQuery;
import dev.leocamacho.topicpractice.jpa.entities.QuestionEntity;
import dev.leocamacho.topicpractice.jpa.entities.QuizEntity;
import dev.leocamacho.topicpractice.models.BaseException;
import dev.leocamacho.topicpractice.models.ErrorCode;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

// ARQUITECTURA: Adaptador de entrada GraphQL para operaciones de quiz
@Controller
public class QuizResolver {

    private final CreateQuizHandler createQuizHandler;
    private final GetQuizQuestionsQuery getQuizQuestionsQuery;

    public QuizResolver(CreateQuizHandler createQuizHandler,
                        GetQuizQuestionsQuery getQuizQuestionsQuery) {
        this.createQuizHandler = createQuizHandler;
        this.getQuizQuestionsQuery = getQuizQuestionsQuery;
    }

    // GRAPHQL FEATURE: createQuiz
    @MutationMapping
    public QuizEntity createQuiz(@Argument CreateQuizInput input) {
        var command = new CreateQuizHandler.Command(input.courseId(), input.topicId(), input.questionCount());
        return switch (createQuizHandler.handle(command)) {
            case CreateQuizHandler.Result.Success s -> s.quiz();
            case CreateQuizHandler.Result.CourseNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.COURSE_NOT_FOUND).build();
            case CreateQuizHandler.Result.TopicNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.TOPIC_NOT_FOUND).build();
            case CreateQuizHandler.Result.InvalidQuestionCount ignored ->
                throw BaseException.builder().code(ErrorCode.INVALID_QUESTION_COUNT).build();
            case CreateQuizHandler.Result.InsufficientQuestions ignored ->
                throw BaseException.builder().code(ErrorCode.INSUFFICIENT_QUESTIONS).build();
        };
    }

    // GRAPHQL FEATURE: resolver para quiz.questions
    @SchemaMapping
    public List<QuestionEntity> questions(QuizEntity quiz) {
        return switch (getQuizQuestionsQuery.query(quiz.getId())) {
            case GetQuizQuestionsQuery.Result.Success s -> s.questions();
            case GetQuizQuestionsQuery.Result.QuizNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.QUESTION_NOT_FOUND).build();
        };
    }
}
