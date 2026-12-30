package com.bandcraft.ai.grading;

public class AiEvaluationParseException extends RuntimeException {

    public AiEvaluationParseException(String message) {
        super(message);
    }

    public AiEvaluationParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
