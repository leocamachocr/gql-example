package dev.leocamacho.topicpractice.graphql.resolvers;

import dev.leocamacho.topicpractice.models.BaseException;
import graphql.ErrorType;
import graphql.GraphQLError;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.stereotype.Component;

import java.util.Map;

// ARQUITECTURA: Traduce BaseException a errores GraphQL estructurados con extensions
@Component
public class GraphQlExceptionHandler extends DataFetcherExceptionResolverAdapter {

    @Override
    protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
        if (!(ex instanceof BaseException base)) return null;

        return GraphQLError.newError()
                .errorType(ErrorType.DataFetchingException)
                .message(base.code().message())
                .extensions(Map.of(
                        "code", base.code().name(),
                        "httpStatus", base.code().httpStatus()))
                .path(env.getExecutionStepInfo().getPath())
                .location(env.getField().getSourceLocation())
                .build();
    }
}
