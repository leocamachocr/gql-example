package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.handlers.commands.impl.RecalculateProgressHandlerImpl;
import dev.leocamacho.topicpractice.handlers.queries.GetWeakTopicsQuery;
import dev.leocamacho.topicpractice.jpa.entities.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.test.tester.ExecutionGraphQlServiceTester;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import reactor.core.publisher.Sinks;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class WeakTopicsResolverTest {

    @Autowired
    private ExecutionGraphQlService graphQlService;

    private GraphQlTester graphQlTester;

    @BeforeEach
    void setup() {
        graphQlTester = ExecutionGraphQlServiceTester.create(graphQlService);
    }

    @MockitoBean
    private GetWeakTopicsQuery getWeakTopicsQuery;

    @MockitoBean
    private RecalculateProgressHandlerImpl recalculateProgressHandler;

    @Test
    void getWeakTopics_retorna_solo_topicos_con_masteryLevel_LOW() {
        var userId = UUID.randomUUID();

        var user = new UserEntity();
        user.setId(userId);

        var topic = new TopicEntity();
        topic.setId(UUID.randomUUID());
        topic.setName("IAM Roles");

        var progress = new TopicProgressEntity();
        progress.setId(UUID.randomUUID());
        progress.setUser(user);
        progress.setTopic(topic);
        progress.setCorrectAnswers(1);
        progress.setTotalAnswers(5);
        progress.setMasteryScore(20);  // LOW

        when(getWeakTopicsQuery.query(userId)).thenReturn(
                new GetWeakTopicsQuery.Result.Success(List.of(progress)));

        when(recalculateProgressHandler.getProgressSink())
                .thenReturn(Sinks.many().multicast().onBackpressureBuffer());

        graphQlTester.document("""
                query WeakTopics($userId: ID!) {
                    getWeakTopics(userId: $userId) {
                        masteryScore
                        masteryLevel
                    }
                }
                """)
                .variable("userId", userId.toString())
                .execute()
                .path("getWeakTopics[0].masteryLevel").entity(String.class).isEqualTo("LOW")
                .path("getWeakTopics[0].masteryScore").entity(Integer.class).isEqualTo(20);
    }
}
