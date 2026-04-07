package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.handlers.commands.impl.RecalculateProgressHandlerImpl;
import dev.leocamacho.topicpractice.handlers.queries.GetWeakTopicsQuery;
import dev.leocamacho.topicpractice.jpa.entities.TopicProgressEntity;
import dev.leocamacho.topicpractice.models.BaseException;
import dev.leocamacho.topicpractice.models.ErrorCode;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SubscriptionMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.UUID;

// ARQUITECTURA: Adaptador de entrada — traduce GraphQL a handlers, nunca contiene lógica
@Controller
public class TopicProgressResolver {

    private final GetWeakTopicsQuery getWeakTopicsQuery;
    private final RecalculateProgressHandlerImpl recalculateProgressHandler;

    public TopicProgressResolver(GetWeakTopicsQuery getWeakTopicsQuery,
                                 RecalculateProgressHandlerImpl recalculateProgressHandler) {
        this.getWeakTopicsQuery = getWeakTopicsQuery;
        this.recalculateProgressHandler = recalculateProgressHandler;
    }

    // GRAPHQL FEATURE: getWeakTopics
    @QueryMapping
    public List<TopicProgressEntity> getWeakTopics(@Argument UUID userId) {
        return switch (getWeakTopicsQuery.query(userId)) {
            case GetWeakTopicsQuery.Result.Success s -> s.topics();
            case GetWeakTopicsQuery.Result.UserNotFound ignored ->
                throw BaseException.builder().code(ErrorCode.USER_NOT_FOUND).build();
        };
    }

    // GRAPHQL FEATURE: topicProgressUpdated — suscripción filtrada por usuario y tópico
    @SubscriptionMapping
    public Flux<TopicProgressEntity> topicProgressUpdated(@Argument UUID userId,
                                                           @Argument UUID topicId) {
        return recalculateProgressHandler.getProgressSink()
                .asFlux()
                .filter(p -> p.getUser().getId().equals(userId)
                        && p.getTopic().getId().equals(topicId));
    }
}
