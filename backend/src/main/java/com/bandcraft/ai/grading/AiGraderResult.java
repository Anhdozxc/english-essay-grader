package com.bandcraft.ai.grading;

public record AiGraderResult(
        String rawJson,
        String modelName,
        int promptTokens,
        int completionTokens,
        int latencyMs
) {
}
