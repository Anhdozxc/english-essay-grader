# AGENTS.md — Hiến Pháp Dự Án BandCraft AI

Tài liệu này là **luật kỹ thuật bắt buộc (Project Constitution)** áp dụng cho mọi phiên làm việc của AI Agent và lập trình viên trên dự án **BandCraft AI** (English Essay & IELTS Writing Grader). Mọi thay đổi mã nguồn đều phải tuân thủ tuyệt đối các quy định dưới đây.

---

## 1. Cấu Trúc Monorepo Chuẩn

```text
english-essay-grader/
├── AGENTS.md                 # Hiến pháp dự án & quy tắc làm việc bắt buộc
├── DESIGN.md                 # Design System "Editorial Precision" + Motion System
├── SPEC.md                   # Đặc tả kiến trúc, ERD 6 bảng, JSON Schema, Quota & REST APIs
├── docker-compose.yml        # Hạ tầng local (PostgreSQL 16 tại cổng 5432)
├── .env.example              # Mẫu biến môi trường (KHÔNG chứa secret thật)
├── .gitignore                # Quy tắc loại trừ file build, .env, IDE, OS
├── docs/
│   └── stitch/               # 9 màn hình HTML chuẩn gốc từ Stitch MCP (tham chiếu UI 1:1)
├── backend/                  # Spring Boot 3 REST API (Java 21, Maven)
└── frontend/                 # Next.js App Router Web Application (TypeScript, Tailwind CSS)
```

---

## 2. Kiến Trúc & Công Nghệ (Tech Stack)

### 2.1. Backend (`/backend`)
- **Framework & Runtime:** Spring Boot 3.4.x, **Java 21 LTS**, Maven Wrapper (`./mvnw` / `mvnw.cmd`).
- **Database & Migration:** **PostgreSQL 16**, quản lý schema hoàn toàn bằng **Flyway** (`src/main/resources/db/migration/V{N}__{description}.sql`). Tuyệt đối dùng `ddl-auto: validate` (không bao giờ dùng `update` hay `create-drop` ở môi trường chính).
- **Security:** Spring Security 6 + Stateless **JWT** (`Bearer <token>`), mã hóa mật khẩu bằng `BCryptPasswordEncoder`, phân quyền `ROLE_USER` và `ROLE_ADMIN`.
- **API Documentation:** **SpringDoc OpenAPI 2** (`/swagger-ui.html`, `/v3/api-docs`).
- **Testing:** **JUnit 5**, **Spring MockMvc**, **AssertJ**, Mockito, H2 (chế độ tương thích PostgreSQL cho test độc lập) / PostgreSQL 16 thực tế khi Docker hoạt động.

### 2.2. Frontend (`/frontend`)
- **Framework:** **Next.js** (App Router, React, **TypeScript** `strict: true`).
- **Styling & Design Tokens:** **Tailwind CSS** cấu hình đồng bộ 100% bảng màu (`Editorial Precision` tokens từ `DESIGN.md`) và bộ 3 Google Fonts qua `next/font/google`:
  - `Plus Jakarta Sans` — Display, Headlines & Band Score readouts (`tabular-nums`).
  - `Inter` — UI Controls, Navigation, Rubric Cards & Micro-badges (`tabular-nums`).
  - `Newsreader` — Essay Reading Pane & Band 8.0+ Rewrites (`18px / 30px`).
- **Motion & UI Libraries:**
  - `framer-motion` — Spring micro-interactions, Kinetic reveals, Cursor-tracking Spotlight.
  - `lenis` — Smooth inertial scrolling cho Showcase surfaces.
  - `lucide-react` — Hệ thống icon sắc nét, đồng nhất stroke width.
  - `recharts` — Biểu đồ Band Score Trend & IELTS 4-Criteria Radar ở Dashboard.
  - `clsx` + `tailwind-merge` — Helper `cn()` kết hợp class an toàn.

---

## 3. Luật TDD Bắt Buộc (Strict Red → Green → Refactor)

**Mọi logic nghiệp vụ ở `/backend` bắt buộc triển khai theo chu trình Test-Driven Development (TDD):**

1. **RED (Viết Test trước & Xác nhận Fail):**
   - Trước khi viết bất kỳ class Service, Validator, Security Filter hay Controller nghiệp vụ nào, phải viết Unit Test hoặc MockMvc Integration Test mô tả đúng hành vi kỳ vọng và các biên lỗi (edge cases).
   - Chạy `./mvnw test` để xác nhận test **FAIL** đúng lý do dự kiến.
2. **GREEN (Viết Code tối thiểu để Pass):**
   - Viết mã nguồn thực thi chuẩn xác để toàn bộ test chuyển sang **PASS**.
3. **REFACTOR (Làm sạch mã nguồn):**
   - Tối ưu cấu trúc, tách hàm/DTO rõ ràng trong khi giữ toàn bộ test suite luôn xanh.

**Danh mục nghiệp vụ BẮT BUỘC áp dụng TDD 100%:**
- **Auth & JWT:** Đăng ký, đăng nhập, sinh/giải mã JWT, chặn token hết hạn/sai chữ ký (`401 Unauthorized`).
- **AI JSON Parser & Validator:** Parse kết quả chấm từ LLM sang schema 4 tiêu chí, xử lý markdown code fences, thiếu trường, điểm ngoài biên `[0.0, 9.0]` hoặc lệch bước `0.5`.
- **Công thức làm tròn Overall Band chuẩn IELTS (`0.5` gần nhất):** Phải có parameterized test kiểm chứng đầy đủ các mốc `.00`, `.125 -> .0`, `.25 -> .5`, `.375 -> .5`, `.50`, `.625 -> .5`, `.75 -> +1.0`, `.875 -> +1.0` (ví dụ: `6.25 -> 6.5`, `6.125 -> 6.0`, `6.75 -> 7.0`).
- **Quota & Word Count:** Giới hạn gói Free tối đa **2 lượt chấm/ngày**, kiểm tra độ dài bài viết **50–1000 từ**, trừ/hoàn lượt an toàn khi AI lỗi, và luồng chấm lại nhiều phiên bản `v1 -> v2 -> v3`.
- **Admin RBAC:** Đảm bảo `ROLE_USER` bị chặn `403 Forbidden` trên toàn bộ `/api/v1/admin/**` và chỉ `ROLE_ADMIN` được phép thao tác.

---

## 4. Luật Thiết Kế & Motion Craft

1. **Nguồn tham chiếu giao diện duy nhất:** Mọi màn hình Frontend phải bám sát cấu trúc bố cục, hệ màu và typography trong `DESIGN.md` cùng 9 bản thiết kế gốc tại `docs/stitch/*.html`.
2. **Phân tách 2 chế độ chuyển động (Dual-Mode Motion):**
   - **Showcase Mode** (*Landing Page, Auth, Score Reveal*): Sử dụng `AuroraBackground`, `SpotlightCard`, Parallax typography dưới thẻ kính `backdrop-blur-xl`, Moving Gradient Border CTA, Kinetic Text Reveal và `SmoothScrollProvider` (`lenis`).
   - **Calm Focus Mode** (*Writing Studio, Essay Reading & Inline Grading Pane, Admin*): Tắt hiệu ứng nền chuyển động mạnh và scroll-hijack; chỉ dùng spring micro-interactions 60fps mượt mà, không gây xao nhãng khi viết và đọc bài dài.
3. **Tôn trọng `prefers-reduced-motion`:** Tất cả component trong `frontend/src/components/motion/` bắt buộc hỗ trợ `useReducedMotion()` / `@media (prefers-reduced-motion: reduce)`.

---

## 5. Luật An Toàn & Kỷ Luật Chặng (Safety & Stage Gate Rules)

1. **Chỉ thực hiện đúng 1 Chặng mỗi lần:** Chỉ code phạm vi của Chặng được User giao; tuyệt đối không tự ý code lấn sang nghiệp vụ của các Chặng sau.
2. **Bảo mật Secret tuyệt đối:**
   - KHÔNG BAO GIỜ hardcode mật khẩu DB, `JWT_SECRET`, hay `GEMINI_API_KEY` / `OPENAI_API_KEY` trực tiếp trong mã nguồn Java, TypeScript hoặc `application.yml`.
   - Mọi thông tin nhạy cảm phải đọc qua biến môi trường (`${ENV_VAR:safe_dev_placeholder_only_when_appropriate}` hoặc fail-fast ở production) và chỉ ghi mẫu vào `.env.example`.
3. **Cổng kiểm chứng bắt buộc (Zero-Error Gate):**
   - Trước khi báo cáo hoàn thành bất kỳ tác vụ nào, bắt buộc chạy thành công:
     - Backend: `./mvnw test` (0 lỗi compile, 100% test xanh).
     - Frontend: `npm run build` (0 lỗi TypeScript, 0 lỗi ESLint/Next build).
4. **Cấm tự ý Git Commit / Git Push:**
   - **TUYỆT ĐỐI KHÔNG** chạy `git commit`, `git commit --amend`, hay `git push` khi User chưa kiểm tra trên trình duyệt và xác nhận duyệt commit.
