package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.handlers.commands.CreateQuestionHandler;
import dev.leocamacho.topicpractice.handlers.queries.GetQuestionsByTopicQuery;
import dev.leocamacho.topicpractice.jpa.entities.QuestionEntity;
import dev.leocamacho.topicpractice.jpa.entities.QuestionType;
import dev.leocamacho.topicpractice.jpa.entities.TopicEntity;
import dev.leocamacho.topicpractice.jpa.repositories.AnswerOptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class PaginationResolverTest {

    @Autowired
    private ExecutionGraphQlService graphQlService;

    private GraphQlTester graphQlTester;

    @BeforeEach
    void setup() {
        graphQlTester = ExecutionGraphQlServiceTester.create(graphQlService);
    }

    @MockitoBean
    private GetQuestionsByTopicQuery getQuestionsByTopicQuery;

    @MockitoBean
    private CreateQuestionHandler createQuestionHandler;

    @MockitoBean
    private AnswerOptionRepository answerOptionRepository;

    @Test
    void getQuestionsByTopic_con_first3_retorna_3_edges_y_pageInfo_correcto() {
        var topicId = UUID.randomUUID();
        var topic = new TopicEntity();
        topic.setId(topicId);

        var questions = IntStream.range(0, 3).mapToObj(i -> {
            var q = new QuestionEntity();
            q.setId(UUID.randomUUID());
            q.setContent("Pregunta " + (i + 1));
            q.setType(QuestionType.MULTIPLE_CHOICE);
            q.setTopic(topic);
            return q;
        }).toList();

        when(getQuestionsByTopicQuery.query(any())).thenReturn(
                new GetQuestionsByTopicQuery.Result.Success(questions, true, "Mg=="));

        graphQlTester.document("""
                query Questions($topicId: ID!, $first: Int) {
                    getQuestionsByTopic(topicId: $topicId, first: $first) {
                        edges {
                            node { content }
                            cursor
                        }
                        pageInfo {
                            hasNextPage
                            endCursor
                        }
                    }
                }
                """)
                .variable("topicId", topicId.toString())
                .variable("first", 3)
                .execute()
                .path("getQuestionsByTopic.edges").entityList(Object.class).hasSize(3)
                .path("getQuestionsByTopic.pageInfo.hasNextPage").entity(Boolean.class).isEqualTo(true);
    }
}
