package com.bandcraft.ai.essay;

import com.bandcraft.ai.prompt.TaskType;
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
@Table(name = "essays")
public class Essay {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "prompt_id")
    private UUID promptId;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 30)
    private TaskType taskType = TaskType.IELTS_TASK_2;

    @Column(name = "custom_prompt_text", columnDefinition = "TEXT")
    private String customPromptText;

    @Column(name = "draft_content", nullable = false, columnDefinition = "TEXT")
    private String draftContent = "";

    @Column(name = "word_count", nullable = false)
    private int wordCount = 0;

    @Column(name = "time_spent_seconds", nullable = false)
    private int timeSpentSeconds = 0;

    @Column(name = "latest_version_no", nullable = false)
    private int latestVersionNo = 1;

    @Column(name = "latest_overall_band", precision = 2, scale = 1)
    private BigDecimal latestOverallBand;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private EssayStatus status = EssayStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Essay() {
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
        if (this.draftContent == null) {
            this.draftContent = "";
        }
        if (this.status == null) {
            this.status = EssayStatus.DRAFT;
        }
        if (this.latestVersionNo < 1) {
            this.latestVersionNo = 1;
        }
        if (this.latestOverallBand != null) {
            this.latestOverallBand = this.latestOverallBand.setScale(1, RoundingMode.HALF_UP);
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
        if (this.draftContent == null) {
            this.draftContent = "";
        }
        if (this.latestOverallBand != null) {
            this.latestOverallBand = this.latestOverallBand.setScale(1, RoundingMode.HALF_UP);
        }
    }

    public void touchUpdatedAt() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public UUID getPromptId() {
        return promptId;
    }

    public void setPromptId(UUID promptId) {
        this.promptId = promptId;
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

    public String getCustomPromptText() {
        return customPromptText;
    }

    public void setCustomPromptText(String customPromptText) {
        this.customPromptText = customPromptText;
    }

    public String getDraftContent() {
        return draftContent;
    }

    public void setDraftContent(String draftContent) {
        this.draftContent = draftContent == null ? "" : draftContent;
    }

    public int getWordCount() {
        return wordCount;
    }

    public void setWordCount(int wordCount) {
        this.wordCount = Math.max(0, wordCount);
    }

    public int getTimeSpentSeconds() {
        return timeSpentSeconds;
    }

    public void setTimeSpentSeconds(int timeSpentSeconds) {
        this.timeSpentSeconds = Math.max(0, timeSpentSeconds);
    }

    public int getLatestVersionNo() {
        return latestVersionNo;
    }

    public void setLatestVersionNo(int latestVersionNo) {
        this.latestVersionNo = latestVersionNo;
    }

    public BigDecimal getLatestOverallBand() {
        return latestOverallBand;
    }

    public void setLatestOverallBand(BigDecimal latestOverallBand) {
        this.latestOverallBand = latestOverallBand == null ? null : latestOverallBand.setScale(1, RoundingMode.HALF_UP);
    }

    public EssayStatus getStatus() {
        return status;
    }

    public void setStatus(EssayStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
