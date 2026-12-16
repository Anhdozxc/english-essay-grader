-- =============================================================================
-- BandCraft AI — V1 Initial Database Schema (6 Core Tables)
-- Compatible with PostgreSQL 16 (Production) & H2 PostgreSQL Mode (Tests)
-- =============================================================================

-- 1. users
CREATE TABLE users (
    id              UUID PRIMARY KEY,
    email           VARCHAR(255) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(150) NOT NULL,
    role            VARCHAR(20)  NOT NULL DEFAULT 'USER',
    plan_tier       VARCHAR(20)  NOT NULL DEFAULT 'FREE',
    target_band     NUMERIC(2, 1) NOT NULL DEFAULT 7.0,
    credit_balance  INTEGER      NOT NULL DEFAULT 0,
    pro_expires_at  TIMESTAMP WITH TIME ZONE,
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT chk_users_plan_tier CHECK (plan_tier IN ('FREE', 'PRO')),
    CONSTRAINT chk_users_target_band CHECK (target_band >= 0.0 AND target_band <= 9.0),
    CONSTRAINT chk_users_credit_balance CHECK (credit_balance >= 0)
);

-- 2. writing_prompts
CREATE TABLE writing_prompts (
    id               UUID PRIMARY KEY,
    slug             VARCHAR(180) NOT NULL,
    title            VARCHAR(255) NOT NULL,
    task_type        VARCHAR(30)  NOT NULL,
    topic_category   VARCHAR(100) NOT NULL,
    difficulty_band  NUMERIC(2, 1) NOT NULL DEFAULT 6.5,
    prompt_text      TEXT         NOT NULL,
    vocab_hints_json TEXT,
    is_custom        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by       UUID,
    is_published     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_writing_prompts_slug UNIQUE (slug),
    CONSTRAINT fk_writing_prompts_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_writing_prompts_task_type CHECK (task_type IN ('IELTS_TASK_1', 'IELTS_TASK_2', 'GENERAL_ESSAY')),
    CONSTRAINT chk_writing_prompts_difficulty CHECK (difficulty_band >= 0.0 AND difficulty_band <= 9.0)
);

CREATE INDEX idx_writing_prompts_filter ON writing_prompts (is_published, is_custom, task_type, topic_category);

-- 3. essays
CREATE TABLE essays (
    id                  UUID PRIMARY KEY,
    user_id             UUID         NOT NULL,
    prompt_id           UUID,
    title               VARCHAR(255) NOT NULL,
    task_type           VARCHAR(30)  NOT NULL,
    custom_prompt_text  TEXT,
    latest_version_no   INTEGER      NOT NULL DEFAULT 1,
    latest_overall_band NUMERIC(2, 1),
    status              VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_essays_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_essays_prompt FOREIGN KEY (prompt_id) REFERENCES writing_prompts (id) ON DELETE SET NULL,
    CONSTRAINT chk_essays_task_type CHECK (task_type IN ('IELTS_TASK_1', 'IELTS_TASK_2', 'GENERAL_ESSAY')),
    CONSTRAINT chk_essays_status CHECK (status IN ('DRAFT', 'GRADED', 'ARCHIVED')),
    CONSTRAINT chk_essays_latest_version CHECK (latest_version_no >= 1),
    CONSTRAINT chk_essays_latest_band CHECK (latest_overall_band IS NULL OR (latest_overall_band >= 0.0 AND latest_overall_band <= 9.0))
);

CREATE INDEX idx_essays_user_updated ON essays (user_id, updated_at DESC);

-- 4. submission_versions
CREATE TABLE submission_versions (
    id                 UUID PRIMARY KEY,
    essay_id           UUID    NOT NULL,
    version_no         INTEGER NOT NULL,
    content            TEXT    NOT NULL,
    word_count         INTEGER NOT NULL,
    time_spent_seconds INTEGER NOT NULL DEFAULT 0,
    submitted_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_submission_versions_essay_version UNIQUE (essay_id, version_no),
    CONSTRAINT fk_submission_versions_essay FOREIGN KEY (essay_id) REFERENCES essays (id) ON DELETE CASCADE,
    CONSTRAINT chk_submission_versions_no CHECK (version_no >= 1),
    CONSTRAINT chk_submission_versions_word_count CHECK (word_count >= 50 AND word_count <= 1000),
    CONSTRAINT chk_submission_versions_time CHECK (time_spent_seconds >= 0)
);

CREATE INDEX idx_submission_versions_essay ON submission_versions (essay_id, version_no DESC);

-- 5. ai_evaluations
CREATE TABLE ai_evaluations (
    id                      UUID PRIMARY KEY,
    submission_version_id   UUID          NOT NULL,
    task_response           NUMERIC(2, 1) NOT NULL,
    coherence_cohesion      NUMERIC(2, 1) NOT NULL,
    lexical_resource        NUMERIC(2, 1) NOT NULL,
    grammatical_range       NUMERIC(2, 1) NOT NULL,
    overall_band            NUMERIC(2, 1) NOT NULL,
    summary_feedback        TEXT          NOT NULL,
    criteria_feedback_json  TEXT          NOT NULL,
    annotations_json        TEXT          NOT NULL,
    band8_upgrades_json     TEXT          NOT NULL,
    model_name              VARCHAR(80)   NOT NULL,
    latency_ms              INTEGER       NOT NULL DEFAULT 0,
    created_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_ai_evaluations_submission UNIQUE (submission_version_id),
    CONSTRAINT fk_ai_evaluations_submission FOREIGN KEY (submission_version_id) REFERENCES submission_versions (id) ON DELETE CASCADE,
    CONSTRAINT chk_ai_eval_tr CHECK (task_response >= 0.0 AND task_response <= 9.0),
    CONSTRAINT chk_ai_eval_cc CHECK (coherence_cohesion >= 0.0 AND coherence_cohesion <= 9.0),
    CONSTRAINT chk_ai_eval_lr CHECK (lexical_resource >= 0.0 AND lexical_resource <= 9.0),
    CONSTRAINT chk_ai_eval_gra CHECK (grammatical_range >= 0.0 AND grammatical_range <= 9.0),
    CONSTRAINT chk_ai_eval_overall CHECK (overall_band >= 0.0 AND overall_band <= 9.0),
    CONSTRAINT chk_ai_eval_latency CHECK (latency_ms >= 0)
);

-- 6. credit_transactions
CREATE TABLE credit_transactions (
    id                    UUID PRIMARY KEY,
    user_id               UUID        NOT NULL,
    submission_version_id UUID,
    tx_type               VARCHAR(40) NOT NULL,
    amount                INTEGER     NOT NULL,
    balance_after         INTEGER     NOT NULL,
    payment_ref           VARCHAR(100),
    status                VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    note                  TEXT,
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_credit_tx_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_credit_tx_submission FOREIGN KEY (submission_version_id) REFERENCES submission_versions (id) ON DELETE SET NULL,
    CONSTRAINT chk_credit_tx_type CHECK (tx_type IN (
        'DAILY_FREE_USAGE',
        'PRO_UPGRADE_VIETQR',
        'CREDIT_TOPUP',
        'ESSAY_GRADING_DEBIT',
        'ADMIN_ADJUSTMENT'
    )),
    CONSTRAINT chk_credit_tx_status CHECK (status IN ('PENDING', 'COMPLETED', 'REJECTED')),
    CONSTRAINT chk_credit_tx_balance_after CHECK (balance_after >= 0)
);

CREATE INDEX idx_credit_tx_user_daily ON credit_transactions (user_id, tx_type, created_at DESC);
