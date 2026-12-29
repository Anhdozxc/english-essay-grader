package com.bandcraft.ai.prompt;

import java.util.Locale;
import java.util.Optional;

public enum TaskType {
    IELTS_TASK_1,
    IELTS_TASK_2,
    GENERAL_ESSAY;

    public static Optional<TaskType> fromString(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (TaskType candidate : values()) {
            if (candidate.name().equals(normalized)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }
}
