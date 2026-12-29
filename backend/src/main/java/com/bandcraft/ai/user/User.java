package com.bandcraft.ai.user;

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
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    public static final int FREE_DAILY_CREDITS_LIMIT = 2;

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private UserRole role = UserRole.USER;

    @Enumerated(EnumType.STRING)
    @Column(name = "plan_tier", nullable = false, length = 20)
    private PlanType planType = PlanType.FREE;

    @Column(name = "current_level", length = 50)
    private String currentLevel;

    @Column(name = "target_band", nullable = false, precision = 2, scale = 1)
    private BigDecimal targetBand = new BigDecimal("7.0");

    @Column(name = "target_exam_date")
    private LocalDate targetExamDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "feedback_language", nullable = false, length = 10)
    private FeedbackLanguage feedbackLanguage = FeedbackLanguage.VI;

    @Column(name = "credit_balance", nullable = false)
    private int creditBalance = 0;

    @Column(name = "daily_credits_used", nullable = false)
    private int dailyCreditsUsed = 0;

    @Column(name = "pro_expires_at")
    private Instant proExpiresAt;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public User() {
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
        if (this.role == null) {
            this.role = UserRole.USER;
        }
        if (this.planType == null) {
            this.planType = PlanType.FREE;
        }
        if (this.targetBand == null) {
            this.targetBand = new BigDecimal("7.0");
        } else {
            this.targetBand = this.targetBand.setScale(1, RoundingMode.HALF_UP);
        }
        if (this.feedbackLanguage == null) {
            this.feedbackLanguage = FeedbackLanguage.VI;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
        if (this.targetBand != null) {
            this.targetBand = this.targetBand.setScale(1, RoundingMode.HALF_UP);
        }
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public PlanType getPlanType() {
        return planType;
    }

    public void setPlanType(PlanType planType) {
        this.planType = planType;
    }

    public String getCurrentLevel() {
        return currentLevel;
    }

    public void setCurrentLevel(String currentLevel) {
        this.currentLevel = currentLevel;
    }

    public BigDecimal getTargetBand() {
        return targetBand;
    }

    public void setTargetBand(BigDecimal targetBand) {
        this.targetBand = targetBand == null ? null : targetBand.setScale(1, RoundingMode.HALF_UP);
    }

    public LocalDate getTargetExamDate() {
        return targetExamDate;
    }

    public void setTargetExamDate(LocalDate targetExamDate) {
        this.targetExamDate = targetExamDate;
    }

    public FeedbackLanguage getFeedbackLanguage() {
        return feedbackLanguage;
    }

    public void setFeedbackLanguage(FeedbackLanguage feedbackLanguage) {
        this.feedbackLanguage = feedbackLanguage;
    }

    public int getCreditBalance() {
        return creditBalance;
    }

    public void setCreditBalance(int creditBalance) {
        this.creditBalance = creditBalance;
    }

    public int getDailyCreditsUsed() {
        return dailyCreditsUsed;
    }

    public void setDailyCreditsUsed(int dailyCreditsUsed) {
        this.dailyCreditsUsed = dailyCreditsUsed;
    }

    public Instant getProExpiresAt() {
        return proExpiresAt;
    }

    public void setProExpiresAt(Instant proExpiresAt) {
        this.proExpiresAt = proExpiresAt;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
