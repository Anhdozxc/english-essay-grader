# SPEC.md — Đặc Tả Kỹ Thuật Hệ Thống BandCraft AI

Đặc tả kỹ thuật chính thức cho **BandCraft AI** — nền tảng luyện viết và chấm bài luận tiếng Anh & IELTS Writing bằng AI theo tiêu chuẩn giám khảo, hỗ trợ inline semantic highlights, nâng cấp câu Band 8.0+ và chấm lại đa phiên bản (`v1 -> v2 -> v3`).

---

## 1. Bản Đồ Màn Hình & Tham Chiếu Thiết Kế Stitch

Toàn bộ 9 màn hình chuẩn được lưu trữ tại `docs/stitch/` và ánh xạ sang kiến trúc App Router của Frontend như sau:

| # | File mẫu Stitch (`docs/stitch/`) | Màn hình sản phẩm | Route dự kiến | Chế độ Motion |
|---|---|---|---|---|
| 1 | `landing-page.html` | SaaS Landing Page | `/` | Showcase (Aurora, Lenis, Spotlight, Kinetic) |
| 2 | `authentication.html` | Sign In & Sign Up | `/login`, `/register` | Showcase (Aurora nhẹ, Glassmorphism, Spotlight) |
| 3 | `prompt-library.html` | IELTS & Academic Prompt Library | `/prompts` | Calm Focus + Card Hover |
| 4 | `writing-studio.html` | Writing Studio Workspace | `/studio`, `/studio/[essayId]` | **Calm Focus** (Zero distraction, 60fps spring) |
| 5 | `ai-grading-results.html` | AI Grading & Inline Highlight Results | `/essays/[essayId]/versions/[versionNo]` | Score Reveal + **Calm Focus** Reading Pane |
| 6 | `my-essays-archive.html` | My Essays Archive | `/essays` | Calm Focus |
| 7 | `progress-analytics.html` | Progress Analytics Dashboard | `/analytics` | Calm Focus + Animated Charts |
| 8 | `profile-settings-upgrade.html` | Profile Settings & Pro Upgrade (VietQR) | `/settings/billing` | Calm Focus + Pro Spotlight Card |
| 9 | `admin-control-panel.html` | Admin Control Panel | `/admin` | Calm Focus |

---

## 2. Sơ Đồ Cơ Sở Dữ Liệu (ERD — 6 Bảng Cốt Lõi)

### 2.1. Sơ Đồ Quan Hệ Thực Thể (Mermaid ERD)

```mermaid
erDiagram
    users ||--o{ writing_prompts : "creates custom"
    users ||--o{ essays : "authors"
    users ||--o{ credit_transactions : "owns ledger"
    writing_prompts ||--o{ essays : "inspires"
    essays ||--|{ submission_versions : "tracks v1..vn"
    submission_versions ||--o| ai_evaluations : "evaluated by"
    submission_versions ||--o{ credit_transactions : "consumes quota"

    users {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        varchar role "USER | ADMIN"
        varchar plan_tier "FREE | PRO"
        numeric target_band "0.0 - 9.0"
        integer credit_balance "default 0"
        timestamptz pro_expires_at
        boolean is_active "default true"
        timestamptz created_at
        timestamptz updated_at
    }

    writing_prompts {
        uuid id PK
        varchar slug UK
        varchar title
        varchar task_type "IELTS_TASK_1 | IELTS_TASK_2 | GENERAL_ESSAY"
        varchar topic_category
        numeric difficulty_band "4.0 - 9.0"
        text prompt_text
        text vocab_hints_json
        boolean is_custom "default false"
        uuid created_by FK
        boolean is_published "default true"
        timestamptz created_at
        timestamptz updated_at
    }

    essays {
        uuid id PK
        uuid user_id FK
        uuid prompt_id FK
        varchar title
        varchar task_type "IELTS_TASK_1 | IELTS_TASK_2 | GENERAL_ESSAY"
        text custom_prompt_text
        integer latest_version_no "default 1"
        numeric latest_overall_band
        varchar status "DRAFT | GRADED | ARCHIVED"
        timestamptz created_at
        timestamptz updated_at
    }

    submission_versions {
        uuid id PK
        uuid essay_id FK
        integer version_no "1, 2, 3..."
        text content
        integer word_count "50 - 1000 when submitted"
        integer time_spent_seconds "default 0"
        timestamptz submitted_at
    }

    ai_evaluations {
        uuid id PK
        uuid submission_version_id UK
        numeric task_response "0.0 - 9.0"
        numeric coherence_cohesion "0.0 - 9.0"
        numeric lexical_resource "0.0 - 9.0"
        numeric grammatical_range "0.0 - 9.0"
        numeric overall_band "0.0 - 9.0 (rounded 0.5)"
        text summary_feedback
        text criteria_feedback_json
        text annotations_json
        text band8_upgrades_json
        varchar model_name
        integer latency_ms
        timestamptz created_at
    }

    credit_transactions {
        uuid id PK
        uuid user_id FK
        uuid submission_version_id FK
        varchar tx_type "DAILY_FREE_USAGE | PRO_UPGRADE_VIETQR | CREDIT_TOPUP | ESSAY_GRADING_DEBIT | ADMIN_ADJUSTMENT"
        integer amount
        integer balance_after
        varchar payment_ref
        varchar status "PENDING | COMPLETED | REJECTED"
        text note
        timestamptz created_at
    }
```

### 2.2. Ràng Buộc Toàn Vẹn Dữ Liệu (Constraints & Indexes)
1. **`users`**:
   - `email` duy nhất (`uk_users_email`), lưu chữ thường đã trim.
   - `role IN ('USER', 'ADMIN')`, `plan_tier IN ('FREE', 'PRO')`, `credit_balance >= 0`.
2. **`writing_prompts`**:
   - `slug` duy nhất (`uk_writing_prompts_slug`).
   - `task_type IN ('IELTS_TASK_1', 'IELTS_TASK_2', 'GENERAL_ESSAY')`.
   - Đề hệ thống có `is_custom = FALSE, is_published = TRUE`; đề cá nhân do học viên tự nhập có `is_custom = TRUE, created_by = users.id`.
3. **`essays`**:
   - Index `(user_id, updated_at DESC)` phục vụ trang **My Essays Archive** và **Progress Analytics**.
   - `status IN ('DRAFT', 'GRADED', 'ARCHIVED')`.
4. **`submission_versions`**:
   - Ràng buộc duy nhất `UNIQUE (essay_id, version_no)` bảo toàn chuỗi phiên bản tuyến tính `v1 -> v2 -> v3`.
   - Ràng buộc `CHECK (word_count BETWEEN 50 AND 1000)` cho mọi phiên bản nộp chấm chính thức.
5. **`ai_evaluations`**:
   - Quan hệ `1-1` chặt với `submission_versions` qua `UNIQUE (submission_version_id)`.
   - Cả 5 cột điểm (`task_response`, `coherence_cohesion`, `lexical_resource`, `grammatical_range`, `overall_band`) đều kiểu `NUMERIC(2,1)` nằm trong `[0.0, 9.0]`.
6. **`credit_transactions`**:
   - Sổ cái bất biến (append-only ledger) theo dõi cả lượt chấm Free hàng ngày (`DAILY_FREE_USAGE`), giao dịch nâng cấp gói Pro qua **VietQR** (`PRO_UPGRADE_VIETQR`), trừ điểm Credit và điều chỉnh từ Admin.
   - Index `(user_id, tx_type, created_at DESC)` giúp truy vấn tức thời số lượt Free đã dùng trong ngày.

---

## 3. Hợp Đồng JSON Schema Chấm Bài IELTS 4 Tiêu Chí

Khi AI Grading Engine nhận đề bài và nội dung `submission_versions.content`, LLM phải trả về JSON tuân thủ nghiêm ngặt hợp đồng dưới đây, và Backend Validator sẽ parse + tái tính toán `overall_band` trước khi lưu DB.

### 3.1. JSON Schema (Draft 2020-12)

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "$id": "https://bandcraft.ai/schemas/ielts-evaluation.v1.json",
  "title": "BandCraftIeltsEvaluation",
  "type": "object",
  "additionalProperties": false,
  "required": [
    "task_response",
    "coherence_cohesion",
    "lexical_resource",
    "grammatical_range",
    "overall_band",
    "summary_feedback",
    "annotations",
    "band8_upgrades"
  ],
  "properties": {
    "task_response": { "$ref": "#/$defs/criterionScore" },
    "coherence_cohesion": { "$ref": "#/$defs/criterionScore" },
    "lexical_resource": { "$ref": "#/$defs/criterionScore" },
    "grammatical_range": { "$ref": "#/$defs/criterionScore" },
    "overall_band": {
      "type": "number",
      "minimum": 0.0,
      "maximum": 9.0,
      "multipleOf": 0.5,
      "description": "Điểm Overall Band chuẩn IELTS làm tròn tới 0.5 gần nhất (Backend luôn tính lại và ghi đè để đảm bảo chính xác tuyệt đối)."
    },
    "summary_feedback": {
      "type": "string",
      "minLength": 30,
      "maxLength": 2000,
      "description": "Nhận xét tổng quan của giám khảo nêu rõ điểm mạnh cốt lõi và nút thắt cần cải thiện để tăng Band."
    },
    "annotations": {
      "type": "array",
      "description": "Danh sách inline highlights ánh xạ trực tiếp lên văn bản bài luận (Newsreader Reading Pane).",
      "items": {
        "type": "object",
        "additionalProperties": false,
        "required": [
          "id",
          "category",
          "criterion",
          "original_text",
          "start_index",
          "end_index",
          "suggested_text",
          "explanation"
        ],
        "properties": {
          "id": { "type": "string" },
          "category": {
            "type": "string",
            "enum": ["GRAMMAR", "VOCABULARY", "COHERENCE", "STRENGTH"]
          },
          "criterion": {
            "type": "string",
            "enum": ["TASK_RESPONSE", "COHERENCE_COHESION", "LEXICAL_RESOURCE", "GRAMMATICAL_RANGE"]
          },
          "original_text": { "type": "string", "minLength": 1 },
          "start_index": { "type": "integer", "minimum": 0 },
          "end_index": { "type": "integer", "minimum": 1 },
          "suggested_text": { "type": "string" },
          "explanation": { "type": "string", "minLength": 10 }
        }
      }
    },
    "band8_upgrades": {
      "type": "array",
      "minItems": 1,
      "maxItems": 5,
      "description": "Các câu viết lại nâng cấp lên chuẩn Band 8.0+ giữ nguyên luận điểm gốc của học viên.",
      "items": {
        "type": "object",
        "additionalProperties": false,
        "required": ["original_sentence", "upgraded_sentence", "improvements"],
        "properties": {
          "original_sentence": { "type": "string", "minLength": 10 },
          "upgraded_sentence": { "type": "string", "minLength": 10 },
          "improvements": {
            "type": "array",
            "minItems": 1,
            "items": { "type": "string" }
          }
        }
      }
    }
  },
  "$defs": {
    "criterionScore": {
      "type": "object",
      "additionalProperties": false,
      "required": ["band", "strengths", "weaknesses", "comment"],
      "properties": {
        "band": {
          "type": "number",
          "minimum": 0.0,
          "maximum": 9.0,
          "multipleOf": 0.5
        },
        "strengths": {
          "type": "array",
          "items": { "type": "string" }
        },
        "weaknesses": {
          "type": "array",
          "items": { "type": "string" }
        },
        "comment": {
          "type": "string",
          "minLength": 15
        }
      }
    }
  }
}
```

### 3.2. Ánh Xạ Màu Ngữ Nghĩa Cho `annotations[].category` (Theo `DESIGN.md`)
- `GRAMMAR` → **Rose (`#EF4444`)**: Nền `#FEF2F2` / gạch chân `2px solid #EF4444`.
- `VOCABULARY` / `COHERENCE` → **Amber (`#F59E0B`)**: Nền `#FFFBEB` / gạch chân `2px solid #F59E0B`.
- `STRENGTH` & `band8_upgrades[]` → **Emerald (`#10B981`)**: Nền `#ECFDF5` / gạch chân `2px solid #10B981`.

---

## 4. Công Thức Làm Tròn Overall Band Chuẩn IELTS (`0.5` Gần Nhất)

Gọi điểm của 4 tiêu chí lần lượt là $TR, CC, LR, GRA \in \{0.0, 0.5, 1.0, \dots, 9.0\}$.

1. **Tính trung bình cộng chính xác:**
   $$\bar{x} = \frac{TR + CC + LR + GRA}{4}$$
2. **Làm tròn chuẩn IELTS tới bước `0.5` gần nhất (nửa điểm làm tròn lên):**
   $$\text{OverallBand} = \frac{\lfloor 2\bar{x} + 0.5 \rfloor}{2}$$
   *(Trong Java cài đặt bằng `BigDecimal`: nhân $\bar{x}$ với `2`, làm tròn `RoundingMode.HALF_UP` về `0` chữ số thập phân, sau đó chia cho `2` với scale `1`.)*

3. **Bảng kiểm chứng các phần dư chuẩn IELTS (Bắt buộc đưa vào JUnit Parameterized Test):**

| Tổng 4 tiêu chí | Trung bình $\bar{x}$ | Phần thập phân | Kết quả Overall Band chuẩn IELTS |
|---:|---:|---:|---:|
| `24.0` | `6.000` | `.000` | **`6.0`** |
| `24.5` | `6.125` | `.125` | **`6.0`** |
| `25.0` | `6.250` | `.250` | **`6.5`** |
| `25.5` | `6.375` | `.375` | **`6.5`** |
| `26.0` | `6.500` | `.500` | **`6.5`** |
| `26.5` | `6.625` | `.625` | **`6.5`** |
| `27.0` | `6.750` | `.750` | **`7.0`** |
| `27.5` | `6.875` | `.875` | **`7.0`** |

---

## 5. Quy Tắc Quota, Độ Dài Bài Viết & Chấm Lại Đa Phiên Bản

### 5.1. Quy Tắc Quota Gói Free & Pro
- **Gói `FREE`:**
  - Được cấp **2 lượt chấm miễn phí mỗi ngày** (`DAILY_FREE_LIMIT = 2`), tính theo ngày lịch múi giờ hệ thống (`Asia/Ho_Chi_Minh`, `00:00:00` – `23:59:59`).
  - Mỗi lượt chấm thành công ghi nhận 1 bản ghi `credit_transactions` loại `DAILY_FREE_USAGE` (`status = 'COMPLETED'`).
  - Nếu đã hết 2 lượt miễn phí trong ngày và `credit_balance == 0`, API nộp chấm trả về `429 Too Many Requests` với mã lỗi `DAILY_QUOTA_EXCEEDED` và thông tin thời điểm reset / hướng dẫn nâng cấp gói Pro.
  - Nếu AI provider gặp lỗi hệ thống (`502/504`), **không trừ lượt** của người dùng (rollback transaction).
- **Gói `PRO` & Credit:**
  - Nếu `plan_tier == 'PRO'` và `pro_expires_at > now()`, người dùng được chấm không giới hạn lượt ngày.
  - Nếu tài khoản có `credit_balance > 0` sau khi hết 2 lượt Free ngày, hệ thống trừ `1` credit (`ESSAY_GRADING_DEBIT`).

### 5.2. Quy Tắc Độ Dài Bài Viết (`50–1000` từ)
- Hàm đếm từ chuẩn hóa khoảng trắng: `content.trim().split("\\s+")` (trả `0` nếu chuỗi rỗng).
- **Lưu nháp (`DRAFT`)**: Cho phép lưu mọi độ dài (`0–2000` từ) để không mất dữ liệu khi đang gõ, **không tiêu tốn quota**.
- **Nộp chấm AI (`SUBMIT FOR GRADING`)**: Bắt buộc **`50 <= wordCount <= 1000`**:
  - `< 50` từ → `400 Bad Request` (`ESSAY_TOO_SHORT`: bài quá ngắn để đánh giá chính xác cấu trúc học thuật).
  - `> 1000` từ → `400 Bad Request` (`ESSAY_TOO_LONG`: vượt giới hạn độ dài bài thi IELTS/Academic chuẩn).

### 5.3. Quy Tắc Chấm Lại Nhiều Phiên Bản (`v1 -> v2 -> v3`)
- Mỗi chủ đề bài viết của học viên được đại diện bởi một bản ghi `essays`.
- Lần nộp chấm đầu tiên khởi tạo `submission_versions` với `version_no = 1` (`v1`).
- Sau khi xem nhận xét inline và gợi ý `band8_upgrades`, học viên có thể chỉnh sửa bài ngay trong Writing Studio và bấm **"Re-grade Revision"**:
  - Hệ thống kiểm tra lại điều kiện `50–1000` từ và Quota hiện có.
  - Tạo bản ghi `submission_versions` tiếp theo với `version_no = latest_version_no + 1` (`v2`, `v3`, ...), giữ nguyên toàn bộ lịch sử văn bản và điểm số của các phiên bản trước.
  - Cập nhật `essays.latest_version_no` và `essays.latest_overall_band` để hiển thị mức tăng tiến (ví dụ: `v1: Band 6.0 → v2: Band 6.5 → v3: Band 7.5 (+1.5)`).

---

## 6. Lộ Trình REST API Endpoints Theo Từng Chặng

*(Lưu ý: Chặng 1 chỉ triển khai duy nhất `GET /api/health` để xác thực hạ tầng khung).*

### Chặng 1 — Foundation, Design Constitution & Health Check (Hiện tại)
| Method | Endpoint | Auth | Mô tả |
|---|---|---|---|
| `GET` | `/api/health` | Public | Kiểm tra trạng thái sống của Backend: `{"status":"UP","service":"bandcraft-ai"}` |

### Chặng 2 — Authentication (JWT), User Profile & Prompt Library
| Method | Endpoint | Auth | Mô tả |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Public | Đăng ký tài khoản mới (`USER`, gói `FREE`), trả JWT |
| `POST` | `/api/v1/auth/login` | Public | Đăng nhập bằng email & mật khẩu, trả Access/Refresh JWT |
| `POST` | `/api/v1/auth/refresh` | Public | Làm mới Access Token từ Refresh Token hợp lệ |
| `GET` | `/api/v1/users/me` | `USER` | Lấy hồ sơ người dùng, `target_band`, `plan_tier` & trạng thái Quota hôm nay |
| `PATCH` | `/api/v1/users/me` | `USER` | Cập nhật `full_name`, `target_band`, mật khẩu |
| `GET` | `/api/v1/prompts` | Public | Danh sách ngân hàng đề IELTS Task 1/Task 2/General (lọc theo task, chủ đề, band, tìm kiếm) |
| `GET` | `/api/v1/prompts/{slugOrId}` | Public | Xem chi tiết đề bài và `vocab_hints` Band 8.0 |
| `POST` | `/api/v1/prompts/custom` | `USER` | Tạo đề bài tự chọn cá nhân (`is_custom = true`) |

### Chặng 3 — Writing Studio, AI Grading Engine & Multi-Version History
| Method | Endpoint | Auth | Mô tả |
|---|---|---|---|
| `POST` | `/api/v1/essays` | `USER` | Khởi tạo bài viết mới (gắn với `prompt_id` hoặc đề tự nhập) |
| `GET` | `/api/v1/essays` | `USER` | Danh sách **My Essays Archive** (lọc theo `status`, `task_type`, sắp xếp theo ngày/band, phân trang) |
| `GET` | `/api/v1/essays/{essayId}` | `USER` | Lấy thông tin bài luận kèm danh sách tóm tắt các phiên bản `v1 -> v2 -> v3` |
| `PUT` | `/api/v1/essays/{essayId}/draft` | `USER` | Auto-save bản nháp đang viết trong Writing Studio (không tốn lượt) |
| `POST` | `/api/v1/essays/{essayId}/submissions` | `USER` | Nộp chấm bài (`v1`) hoặc chấm lại bản sửa (`v2`, `v3`); kiểm tra `50–1000` từ, trừ Quota, gọi AI & làm tròn Band 0.5 |
| `GET` | `/api/v1/essays/{essayId}/versions/{versionNo}` | `USER` | Xem toàn văn phiên bản `vN` cùng kết quả chấm 4 tiêu chí, `annotations[]` và `band8_upgrades[]` |
| `DELETE` | `/api/v1/essays/{essayId}` | `USER` | Chuyển bài viết sang trạng thái `ARCHIVED` |

### Chặng 4 — Progress Analytics Dashboard & VietQR Pro Upgrade
| Method | Endpoint | Auth | Mô tả |
|---|---|---|---|
| `GET` | `/api/v1/analytics/summary` | `USER` | Thống kê tổng quan: Band trung bình, mức tăng tiến so với `target_band`, tổng bài đã chấm, chuỗi ngày luyện tập |
| `GET` | `/api/v1/analytics/band-trend` | `USER` | Chuỗi thời gian điểm Overall Band phục vụ biểu đồ Line/Area (`recharts`) |
| `GET` | `/api/v1/analytics/criteria-breakdown` | `USER` | Điểm trung bình 4 tiêu chí (`TR`, `CC`, `LR`, `GRA`) phục vụ biểu đồ Radar |
| `GET` | `/api/v1/users/me/quota` | `USER` | Chi tiết số lượt Free còn lại hôm nay (`2 - used`), `credit_balance` và thời điểm reset |
| `POST` | `/api/v1/billing/vietqr/orders` | `USER` | Tạo đơn nâng cấp Pro / nạp Credit, sinh mã tham chiếu `payment_ref` & payload QR VietQR (`PENDING`) |
| `GET` | `/api/v1/billing/transactions` | `USER` | Lịch sử giao dịch nâng cấp & sổ cái sử dụng lượt chấm |

### Chặng 5 — Admin Control Panel, RBAC & Production Readiness
| Method | Endpoint | Auth | Mô tả |
|---|---|---|---|
| `GET` | `/api/v1/admin/overview` | `ADMIN` | Thống kê toàn hệ thống: tổng học viên, số lượt chấm hôm nay, latency AI trung bình, đơn VietQR chờ duyệt |
| `GET` | `/api/v1/admin/prompts` | `ADMIN` | Danh sách toàn bộ ngân hàng đề (bao gồm cả đề nháp/ẩn) |
| `POST` | `/api/v1/admin/prompts` | `ADMIN` | Thêm mới đề thi IELTS chuẩn vào ngân hàng đề |
| `PUT` | `/api/v1/admin/prompts/{promptId}` | `ADMIN` | Cập nhật nội dung đề thi, `vocab_hints`, trạng thái xuất bản |
| `DELETE` | `/api/v1/admin/prompts/{promptId}` | `ADMIN` | Ẩn hoặc xóa đề thi khỏi ngân hàng đề |
| `GET` | `/api/v1/admin/users` | `ADMIN` | Danh sách người dùng, gói cước, số lượt chấm và trạng thái hoạt động |
| `PATCH` | `/api/v1/admin/users/{userId}` | `ADMIN` | Khóa/mở tài khoản, điều chỉnh `plan_tier` hoặc cộng `credit_balance` (`ADMIN_ADJUSTMENT`) |
| `GET` | `/api/v1/admin/billing/pending` | `ADMIN` | Danh sách giao dịch chuyển khoản VietQR đang chờ xác nhận (`PENDING`) |
| `POST` | `/api/v1/admin/billing/{txId}/approve` | `ADMIN` | Duyệt giao dịch VietQR → kích hoạt gói `PRO` / cộng Credit cho học viên |
| `POST` | `/api/v1/admin/billing/{txId}/reject` | `ADMIN` | Từ chối giao dịch VietQR không hợp lệ kèm ghi chú lý do |
