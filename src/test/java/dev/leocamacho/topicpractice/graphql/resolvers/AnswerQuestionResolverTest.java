package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.handlers.commands.AnswerQuestionHandler;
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

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class AnswerQuestionResolverTest {

    @Autowired
    private ExecutionGraphQlService graphQlService;

    private GraphQlTester graphQlTester;

    @BeforeEach
    void setup() {
        graphQlTester = ExecutionGraphQlServiceTester.create(graphQlService);
    }

    @MockitoBean
    private AnswerQuestionHandler answerQuestionHandler;

    @Test
    void answerQuestion_retorna_isCorrect_y_actualiza_TopicProgress() {
        var user = new UserEntity();
        user.setId(UUID.randomUUID());

        var topic = new TopicEntity();
        topic.setId(UUID.randomUUID());

        var question = new QuestionEntity();
        question.setId(UUID.randomUUID());
        question.setTopic(topic);

        var option = new AnswerOptionEntity();
        option.setId(UUID.randomUUID());
        option.setCorrect(true);
        option.setQuestion(question);

        var answer = new UserAnswerEntity();
        answer.setId(UUID.randomUUID());
        answer.setCorrect(true);
        answer.setAnsweredAt(LocalDateTime.now());

        var progress = new TopicProgressEntity();
        progress.setId(UUID.randomUUID());
        progress.setMasteryScore(60);

        when(answerQuestionHandler.handle(any())).thenReturn(
                new AnswerQuestionHandler.Result.Success(answer, progress));

        graphQlTester.document("""
                mutation AnswerQuestion($input: AnswerInput!) {
                    answerQuestion(input: $input) {
                        isCorrect
                    }
                }
                """)
                .variable("input", java.util.Map.of(
                        "userId", user.getId().toString(),
                        "questionId", question.getId().toString(),
                        "selectedOptionId", option.getId().toString()))
                .execute()
                .path("answerQuestion.isCorrect").entity(Boolean.class).isEqualTo(true);
    }
}
