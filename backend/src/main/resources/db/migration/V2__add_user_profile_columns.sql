-- =============================================================================
-- BandCraft AI — V2 Add User Profile & Learning Goal Columns (Stage 2: F01/F02)
-- Compatible with PostgreSQL 16 (Production) & H2 PostgreSQL Mode (Tests)
-- =============================================================================

ALTER TABLE users ADD COLUMN current_level VARCHAR(50);
ALTER TABLE users ADD COLUMN target_exam_date DATE;
ALTER TABLE users ADD COLUMN feedback_language VARCHAR(10) NOT NULL DEFAULT 'VI';
ALTER TABLE users ADD COLUMN daily_credits_used INTEGER NOT NULL DEFAULT 0;

ALTER TABLE users ADD CONSTRAINT chk_users_feedback_language
    CHECK (feedback_language IN ('VI', 'EN'));

ALTER TABLE users ADD CONSTRAINT chk_users_daily_credits_used
    CHECK (daily_credits_used >= 0);
