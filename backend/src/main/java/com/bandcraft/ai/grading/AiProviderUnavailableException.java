package com.bandcraft.ai.grading;

public class AiProviderUnavailableException extends RuntimeException {

    private final boolean retryable;

    public AiProviderUnavailableException(String message) {
        this(message, null, true);
    }

    public AiProviderUnavailableException(String message, boolean retryable) {
        this(message, null, retryable);
    }

    public AiProviderUnavailableException(String message, Throwable cause) {
        this(message, cause, true);
    }

    public AiProviderUnavailableException(String message, Throwable cause, boolean retryable) {
        super(message, cause);
        this.retryable = retryable;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
