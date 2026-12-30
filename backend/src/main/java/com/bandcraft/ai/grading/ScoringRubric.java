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
@Table(name = "scoring_rubrics")
public class ScoringRubric {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_system", nullable = false, length = 30)
    private ExamSystem examSystem;

    @Column(name = "rubric_version", nullable = false, length = 40)
    private String rubricVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "criterion_code", nullable = false, length = 40)
    private CriterionCode criterionCode;

    @Column(name = "criterion_name", nullable = false, length = 100)
    private String criterionName;

    @Column(name = "min_score", nullable = false, precision = 3, scale = 1)
    private BigDecimal minScore;

    @Column(name = "max_score", nullable = false, precision = 3, scale = 1)
    private BigDecimal maxScore;

    @Column(name = "step", nullable = false, precision = 2, scale = 1)
    private BigDecimal step;

    @Column(name = "descriptors_json", nullable = false, columnDefinition = "TEXT")
    private String descriptorsJson;

    @Column(name = "official_source", nullable = false, length = 255)
    private String officialSource;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ScoringRubric() {
    }

    public UUID getId() {
        return id;
    }

    public ExamSystem getExamSystem() {
        return examSystem;
    }

    public String getRubricVersion() {
        return rubricVersion;
    }

    public CriterionCode getCriterionCode() {
        return criterionCode;
    }

    public String getCriterionName() {
        return criterionName;
    }

    public BigDecimal getMinScore() {
        return minScore;
    }

    public BigDecimal getMaxScore() {
        return maxScore;
    }

    public BigDecimal getStep() {
        return step;
    }

    public String getDescriptorsJson() {
        return descriptorsJson;
    }

    public String getOfficialSource() {
        return officialSource;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
