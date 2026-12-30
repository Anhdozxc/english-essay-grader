package com.bandcraft.ai.grading;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "anchor_essays")
public class AnchorEssay {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_system", nullable = false, length = 30)
    private ExamSystem examSystem;

    @Column(name = "level_label", nullable = false, length = 40)
    private String levelLabel;

    @Column(name = "prompt_text", nullable = false, columnDefinition = "TEXT")
    private String promptText;

    @Column(name = "essay_content", nullable = false, columnDefinition = "TEXT")
    private String essayContent;

    @Column(name = "task_response_score", nullable = false, precision = 3, scale = 1)
    private BigDecimal taskResponseScore;

    @Column(name = "coherence_score", nullable = false, precision = 3, scale = 1)
    private BigDecimal coherenceScore;

    @Column(name = "lexical_score", nullable = false, precision = 3, scale = 1)
    private BigDecimal lexicalScore;

    @Column(name = "grammar_score", nullable = false, precision = 3, scale = 1)
    private BigDecimal grammarScore;

    @Column(name = "overall_score", nullable = false, precision = 3, scale = 1)
    private BigDecimal overallScore;

    @Column(name = "examiner_rationale", nullable = false, columnDefinition = "TEXT")
    private String examinerRationale;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public AnchorEssay() {
    }

    public UUID getId() {
        return id;
    }

    public ExamSystem getExamSystem() {
        return examSystem;
    }

    public String getLevelLabel() {
        return levelLabel;
    }

    public String getPromptText() {
        return promptText;
    }

    public String getEssayContent() {
        return essayContent;
    }

    public BigDecimal getTaskResponseScore() {
        return taskResponseScore;
    }

    public BigDecimal getCoherenceScore() {
        return coherenceScore;
    }

    public BigDecimal getLexicalScore() {
        return lexicalScore;
    }

    public BigDecimal getGrammarScore() {
        return grammarScore;
    }

    public BigDecimal getOverallScore() {
        return overallScore;
    }

    public String getExaminerRationale() {
        return examinerRationale;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
