package com.bandcraft.ai.grading;

import com.bandcraft.ai.user.FeedbackLanguage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ai_evaluations")
public class AiEvaluation {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "submission_version_id", nullable = false, unique = true, updatable = false)
    private UUID submissionVersionId;

    @Column(name = "task_response", nullable = false, precision = 3, scale = 1)
    private BigDecimal taskResponse;

    @Column(name = "coherence_cohesion", nullable = false, precision = 3, scale = 1)
    private BigDecimal coherenceCohesion;

    @Column(name = "lexical_resource", nullable = false, precision = 3, scale = 1)
    private BigDecimal lexicalResource;

    @Column(name = "grammatical_range", nullable = false, precision = 3, scale = 1)
    private BigDecimal grammaticalRange;

    @Column(name = "overall_band", nullable = false, precision = 3, scale = 1)
    private BigDecimal overallBand;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_system", nullable = false, length = 30)
    private ExamSystem examSystem = ExamSystem.IELTS_TASK2;

    @Column(name = "cefr_level", nullable = false, length = 20)
    private String cefrLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "feedback_language", nullable = false, length = 10)
    private FeedbackLanguage feedbackLanguage = FeedbackLanguage.VI;

    @Column(name = "summary_feedback", nullable = false, columnDefinition = "TEXT")
    private String summaryFeedback;

    @Column(name = "criteria_feedback_json", nullable = false, columnDefinition = "TEXT")
    private String criteriaFeedbackJson;

    @Column(name = "annotations_json", nullable = false, columnDefinition = "TEXT")
    private String annotationsJson;

    @Column(name = "band8_upgrades_json", nullable = false, columnDefinition = "TEXT")
    private String band8UpgradesJson;

    @Column(name = "model_name", nullable = false, length = 80)
    private String modelName;

    @Column(name = "rubric_version", nullable = false, length = 40)
    private String rubricVersion;

    @Column(name = "anchor_count_used", nullable = false)
    private int anchorCountUsed;

    @Column(name = "prompt_tokens", nullable = false)
    private int promptTokens;

    @Column(name = "completion_tokens", nullable = false)
    private int completionTokens;

    @Column(name = "latency_ms", nullable = false)
    private int latencyMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public AiEvaluation() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        this.taskResponse = scaleOne(this.taskResponse);
        this.coherenceCohesion = scaleOne(this.coherenceCohesion);
        this.lexicalResource = scaleOne(this.lexicalResource);
        this.grammaticalRange = scaleOne(this.grammaticalRange);
        this.overallBand = scaleOne(this.overallBand);
    }

    private BigDecimal scaleOne(BigDecimal value) {
        return value == null ? null : value.setScale(1, RoundingMode.HALF_UP);
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getSubmissionVersionId() {
        return submissionVersionId;
    }

    public void setSubmissionVersionId(UUID submissionVersionId) {
        this.submissionVersionId = submissionVersionId;
    }

    public BigDecimal getTaskResponse() {
        return taskResponse;
    }

    public void setTaskResponse(BigDecimal taskResponse) {
        this.taskResponse = scaleOne(taskResponse);
    }

    public BigDecimal getCoherenceCohesion() {
        return coherenceCohesion;
    }

    public void setCoherenceCohesion(BigDecimal coherenceCohesion) {
        this.coherenceCohesion = scaleOne(coherenceCohesion);
    }

    public BigDecimal getLexicalResource() {
        return lexicalResource;
    }

    public void setLexicalResource(BigDecimal lexicalResource) {
        this.lexicalResource = scaleOne(lexicalResource);
    }

    public BigDecimal getGrammaticalRange() {
        return grammaticalRange;
    }

    public void setGrammaticalRange(BigDecimal grammaticalRange) {
        this.grammaticalRange = scaleOne(grammaticalRange);
    }

    public BigDecimal getOverallBand() {
        return overallBand;
    }

    public void setOverallBand(BigDecimal overallBand) {
        this.overallBand = scaleOne(overallBand);
    }

    public ExamSystem getExamSystem() {
        return examSystem;
    }

    public void setExamSystem(ExamSystem examSystem) {
        this.examSystem = examSystem;
    }

    public String getCefrLevel() {
        return cefrLevel;
    }

    public void setCefrLevel(String cefrLevel) {
        this.cefrLevel = cefrLevel;
    }

    public FeedbackLanguage getFeedbackLanguage() {
        return feedbackLanguage;
    }

    public void setFeedbackLanguage(FeedbackLanguage feedbackLanguage) {
        this.feedbackLanguage = feedbackLanguage;
    }

    public String getSummaryFeedback() {
        return summaryFeedback;
    }

    public void setSummaryFeedback(String summaryFeedback) {
        this.summaryFeedback = summaryFeedback;
    }

    public String getCriteriaFeedbackJson() {
        return criteriaFeedbackJson;
    }

    public void setCriteriaFeedbackJson(String criteriaFeedbackJson) {
        this.criteriaFeedbackJson = criteriaFeedbackJson;
    }

    public String getAnnotationsJson() {
        return annotationsJson;
    }

    public void setAnnotationsJson(String annotationsJson) {
        this.annotationsJson = annotationsJson;
    }

    public String getBand8UpgradesJson() {
        return band8UpgradesJson;
    }

    public void setBand8UpgradesJson(String band8UpgradesJson) {
        this.band8UpgradesJson = band8UpgradesJson;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public String getRubricVersion() {
        return rubricVersion;
    }

    public void setRubricVersion(String rubricVersion) {
        this.rubricVersion = rubricVersion;
    }

    public int getAnchorCountUsed() {
        return anchorCountUsed;
    }

    public void setAnchorCountUsed(int anchorCountUsed) {
        this.anchorCountUsed = Math.max(0, anchorCountUsed);
    }

    public int getPromptTokens() {
        return promptTokens;
    }

    public void setPromptTokens(int promptTokens) {
        this.promptTokens = Math.max(0, promptTokens);
    }

    public int getCompletionTokens() {
        return completionTokens;
    }

    public void setCompletionTokens(int completionTokens) {
        this.completionTokens = Math.max(0, completionTokens);
    }

    public int getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(int latencyMs) {
        this.latencyMs = Math.max(0, latencyMs);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
