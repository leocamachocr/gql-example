package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.graphql.types.OptionInput;
import dev.leocamacho.topicpractice.graphql.types.QuestionConnection;
import dev.leocamacho.topicpractice.graphql.types.QuestionEdge;
import dev.leocamacho.topicpractice.graphql.types.PageInfo;
import dev.leocamacho.topicpractice.graphql.types.QuestionInput;
import dev.leocamacho.topicpractice.handlers.commands.CreateQuestionHandler;
import dev.leocamacho.topicpractice.handlers.queries.GetQuestionsByTopicQuery;
import dev.leocamacho.topicpractice.jpa.entities.AnswerOptionEntity;
import dev.leocamacho.topicpractice.jpa.entities.QuestionEntity;
import dev.leocamacho.topicpractice.jpa.repositories.AnswerOptionRepository;
import dev.leocamacho.topicpractice.models.BaseException;
import dev.leocamacho.topicpractice.models.ErrorCode;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

// ARQUITECTURA: Adaptador de entrada — traduce GraphQL a handlers, nunca contiene lógica
@Controller
public class QuestionResolver {

    private final GetQuestionsByTopicQuery getQuestionsByTopicQuery;
    private final CreateQuestionHandler createQuestionHandler;
    private final AnswerOptionRepository answerOptionRepository;

    public QuestionResolver(GetQuestionsByTopicQuery getQuestionsByTopicQuery,
                            CreateQuestionHandler createQuestionHandler,
                            AnswerOptionRepository answerOptionRepository) {
        this.getQuestionsByTopicQuery = getQuestionsByTopicQuery;
        this.createQuestionHandler = createQuestionHandler;
        this.answerOptionRepository = answerOptionRepository;
    }

    // GRAPHQL FEATURE: getQuestionsByTopic con paginación cursor-based
    @QueryMapping
    public QuestionConnection getQuestionsByTopic(@Argument UUID topicId,
                                                   @Argument int first,
                                                   @Argument String after) {
        var params = new GetQuestionsByTopicQuery.Params(topicId, first, after);
        return switch (getQuestionsByTopicQuery.query(params)) {
            case GetQuestionsByTopicQuery.Result.Success s -> buildConnection(s, first);
            case GetQuestionsByTopicQuery.Result.TopicNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.TOPIC_NOT_FOUND).build();
        };
    }

    // GRAPHQL FEATURE: Question.options con @BatchMapping — evita el problema N+1
    @BatchMapping(typeName = "Question", field = "options")
    public Map<QuestionEntity, List<AnswerOptionEntity>> options(List<QuestionEntity> questions) {
        var ids = questions.stream().map(QuestionEntity::getId).toList();
        var allOptions = answerOptionRepository.findByQuestionIdIn(ids);
        var byQuestion = allOptions.stream()
                .collect(Collectors.groupingBy(opt -> opt.getQuestion().getId()));
        return questions.stream().collect(Collectors.toMap(
                q -> q,
                q -> byQuestion.getOrDefault(q.getId(), List.of())));
    }

    // GRAPHQL FEATURE: createQuestion
    @MutationMapping
    public QuestionEntity createQuestion(@Argument QuestionInput input) {
        var options = input.options().stream()
                .map(o -> new CreateQuestionHandler.AnswerOptionInput(o.content(), o.isCorrect()))
                .toList();
        var command = new CreateQuestionHandler.Command(input.content(), input.type(), input.topicId(), options);
        return switch (createQuestionHandler.handle(command)) {
            case CreateQuestionHandler.Result.Success s -> s.question();
            case CreateQuestionHandler.Result.TopicNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.TOPIC_NOT_FOUND).build();
            case CreateQuestionHandler.Result.NoCorrectOption ignored ->
                throw BaseException.builder().code(ErrorCode.NO_CORRECT_OPTION).build();
        };
    }

    private QuestionConnection buildConnection(GetQuestionsByTopicQuery.Result.Success s, int first) {
        var edges = IntStream.range(0, s.questions().size())
                .mapToObj(i -> new QuestionEdge(
                        s.questions().get(i),
                        encodeCursor(i)))
                .toList();
        var pageInfo = new PageInfo(s.hasNextPage(), s.endCursor());
        return new QuestionConnection(edges, pageInfo);
    }

    private String encodeCursor(int index) {
        return Base64.getEncoder().encodeToString(
                String.valueOf(index).getBytes(StandardCharsets.UTF_8));
    }
}
