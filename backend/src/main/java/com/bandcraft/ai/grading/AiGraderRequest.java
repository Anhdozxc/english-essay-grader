package com.bandcraft.ai.grading;

import java.util.Map;

public record AiGraderRequest(
        String modelName,
        String systemInstruction,
        String userInput,
        Map<String, Object> responseSchema,
        ExamSystem examSystem
) {
}
