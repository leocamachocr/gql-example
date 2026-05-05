package dev.leocamacho.topicpractice.models;

// ARQUITECTURA: Enum centralizado de errores — evita strings mágicos en resolvers
public enum ErrorCode {
    COURSE_NOT_FOUND(404, "Course not found"),
    TOPIC_NOT_FOUND(404, "Topic not found"),
    QUESTION_NOT_FOUND(404, "Question not found"),
    USER_NOT_FOUND(404, "User not found"),
    INVALID_OPTION(400, "Selected option does not belong to this question"),
    NO_CORRECT_OPTION(400, "Question must have exactly one correct option"),
    NAME_ALREADY_EXISTS(409, "Name already exists"),
    INSUFFICIENT_QUESTIONS(400, "Topic does not have enough questions to create quiz"),
    INVALID_QUESTION_COUNT(400, "Question count must be greater than 0"),
    COMMENT_NOT_FOUND(404, "Comment not found"),
    COMMENT_THREAD_NOT_FOUND(404, "Comment thread not found"),
    SELF_VOTE_NOT_ALLOWED(400, "Cannot vote on your own comment"),
    COMMENT_CONTENT_INVALID(400, "Comment content must be between 1 and 2000 characters");

    private final int httpStatus;
    private final String message;

    ErrorCode(int httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String message() {
        return message;
    }
}
