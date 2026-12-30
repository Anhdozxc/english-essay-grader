package com.bandcraft.ai.grading;

import java.math.BigDecimal;

public enum ExamSystem {
    IELTS_TASK2(
            "IELTS Task 2",
            new BigDecimal("0.0"),
            new BigDecimal("9.0"),
            "Task Response",
            "Coherence & Cohesion",
            "Lexical Resource",
            "Grammatical Range & Accuracy"
    ),
    VSTEP_MOET(
            "VSTEP - Bộ GD&ĐT",
            new BigDecimal("0.0"),
            new BigDecimal("10.0"),
            "Task Fulfillment",
            "Organization",
            "Vocabulary",
            "Grammar"
    );

    private final String displayLabel;
    private final BigDecimal minScore;
    private final BigDecimal maxScore;
    private final String taskResponseLabel;
    private final String coherenceLabel;
    private final String lexicalLabel;
    private final String grammarLabel;

    ExamSystem(
            String displayLabel,
            BigDecimal minScore,
            BigDecimal maxScore,
            String taskResponseLabel,
            String coherenceLabel,
            String lexicalLabel,
            String grammarLabel
    ) {
        this.displayLabel = displayLabel;
        this.minScore = minScore;
        this.maxScore = maxScore;
        this.taskResponseLabel = taskResponseLabel;
        this.coherenceLabel = coherenceLabel;
        this.lexicalLabel = lexicalLabel;
        this.grammarLabel = grammarLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public BigDecimal getMinScore() {
        return minScore;
    }

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public String getTaskResponseLabel() {
        return taskResponseLabel;
    }

    public String getCoherenceLabel() {
        return coherenceLabel;
    }

    public String getLexicalLabel() {
        return lexicalLabel;
    }

    public String getGrammarLabel() {
        return grammarLabel;
    }
}
