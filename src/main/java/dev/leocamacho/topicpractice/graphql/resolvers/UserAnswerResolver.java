package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.graphql.types.AnswerInput;
import dev.leocamacho.topicpractice.handlers.commands.AnswerQuestionHandler;
import dev.leocamacho.topicpractice.jpa.entities.UserAnswerEntity;
import dev.leocamacho.topicpractice.models.BaseException;
import dev.leocamacho.topicpractice.models.ErrorCode;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.stereotype.Controller;

// ARQUITECTURA: Adaptador de entrada — traduce GraphQL a handlers, nunca contiene lógica
@Controller
public class UserAnswerResolver {

    private final AnswerQuestionHandler answerQuestionHandler;

    public UserAnswerResolver(AnswerQuestionHandler answerQuestionHandler) {
        this.answerQuestionHandler = answerQuestionHandler;
    }

    // GRAPHQL FEATURE: answerQuestion
    @MutationMapping
    public UserAnswerEntity answerQuestion(@Argument AnswerInput input) {
        var command = new AnswerQuestionHandler.Command(
                input.userId(), input.questionId(), input.selectedOptionId());
        return switch (answerQuestionHandler.handle(command)) {
            case AnswerQuestionHandler.Result.Success s -> s.answer();
            case AnswerQuestionHandler.Result.UserNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.USER_NOT_FOUND).build();
            case AnswerQuestionHandler.Result.QuestionNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.QUESTION_NOT_FOUND).build();
            case AnswerQuestionHandler.Result.InvalidOption ignored ->
                throw BaseException.builder().code(ErrorCode.INVALID_OPTION).build();
        };
    }
}
