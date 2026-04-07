package dev.leocamacho.topicpractice.models;

// ARQUITECTURA: Excepción de dominio traducida por el DataFetcherExceptionResolver a errores GraphQL
public class BaseException extends RuntimeException {

    private final ErrorCode code;

    private BaseException(ErrorCode code) {
        super(code.message());
        this.code = code;
    }

    public ErrorCode code() {
        return code;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private ErrorCode code;

        public Builder code(ErrorCode code) {
            this.code = code;
            return this;
        }

        public BaseException build() {
            return new BaseException(code);
        }
    }
}
