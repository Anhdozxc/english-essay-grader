package com.bandcraft.ai.grading.dto;

import com.bandcraft.ai.grading.ExamSystem;
import jakarta.validation.constraints.Min;

public record GradeEssayRequest(
        ExamSystem examSystem,
        String content,
        @Min(value = 0, message = "Elapsed time cannot be negative.")
        Integer timeSpentSeconds
) {
    public ExamSystem resolvedExamSystem() {
        return examSystem == null ? ExamSystem.IELTS_TASK2 : examSystem;
    }
}
