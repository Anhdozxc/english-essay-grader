package com.bandcraft.ai.prompt;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "writing_prompts")
public class WritingPrompt {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "slug", nullable = false, unique = true, length = 180)
    private String slug;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 30)
    private TaskType taskType = TaskType.IELTS_TASK_2;

    @Column(name = "topic_category", nullable = false, length = 100)
    private String topicCategory;

    @Column(name = "question_type", nullable = false, length = 40)
    private String questionType = "Opinion";

    @Column(name = "difficulty_band", nullable = false, precision = 2, scale = 1)
    private BigDecimal difficultyBand = new BigDecimal("7.5");

    @Column(name = "prompt_text", nullable = false, columnDefinition = "TEXT")
    private String promptText;

    @Column(name = "vocab_hints_json", columnDefinition = "TEXT")
    private String vocabHintsJson;

    @Column(name = "is_custom", nullable = false)
    private boolean custom = false;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "is_published", nullable = false)
    private boolean published = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public WritingPrompt() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
        if (this.taskType == null) {
            this.taskType = TaskType.IELTS_TASK_2;
        }
        if (this.questionType == null || this.questionType.isBlank()) {
            this.questionType = "Opinion";
        }
        if (this.difficultyBand == null) {
            this.difficultyBand = new BigDecimal("7.5");
        } else {
            this.difficultyBand = this.difficultyBand.setScale(1, RoundingMode.HALF_UP);
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
        if (this.difficultyBand != null) {
            this.difficultyBand = this.difficultyBand.setScale(1, RoundingMode.HALF_UP);
        }
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public TaskType getTaskType() {
        return taskType;
    }

    public void setTaskType(TaskType taskType) {
        this.taskType = taskType;
    }

    public String getTopicCategory() {
        return topicCategory;
    }

    public void setTopicCategory(String topicCategory) {
        this.topicCategory = topicCategory;
    }

    public String getQuestionType() {
        return questionType;
    }

    public void setQuestionType(String questionType) {
        this.questionType = questionType;
    }

    public BigDecimal getDifficultyBand() {
        return difficultyBand;
    }

    public void setDifficultyBand(BigDecimal difficultyBand) {
        this.difficultyBand = difficultyBand == null ? null : difficultyBand.setScale(1, RoundingMode.HALF_UP);
    }

    public String getPromptText() {
        return promptText;
    }

    public void setPromptText(String promptText) {
        this.promptText = promptText;
    }

    public String getVocabHintsJson() {
        return vocabHintsJson;
    }

    public void setVocabHintsJson(String vocabHintsJson) {
        this.vocabHintsJson = vocabHintsJson;
    }

    public boolean isCustom() {
        return custom;
    }

    public void setCustom(boolean custom) {
        this.custom = custom;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UUID createdBy) {
        this.createdBy = createdBy;
    }

    public boolean isPublished() {
        return published;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
