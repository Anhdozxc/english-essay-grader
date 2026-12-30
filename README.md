# BandCraft AI — English Essay & IELTS Writing Grader

BandCraft AI là nền tảng web hỗ trợ luyện viết và chấm bài luận tiếng Anh học thuật cùng IELTS Writing (Task 1, Task 2, General Essay) theo tiêu chuẩn giám khảo. Hệ thống đánh giá bài viết dựa trên 4 tiêu chí chuẩn IELTS, làm tròn điểm Overall Band tới mốc `0.5` gần nhất, chú thích lỗi trực tiếp trên văn bản (inline semantic highlights), gợi ý nâng cấp câu lên mức Band 8.0+ và lưu vết lịch sử chấm lại qua nhiều phiên bản (`v1 -> v2 -> v3`).

---

## 1. Thiết Kế & Tài Liệu Kỹ Thuật

- **Figma UI/UX Design:** [BandCraft AI — Figma Design](https://www.figma.com/design/lwVXOD7xsjkorQrLzaivYj/Untitled?node-id=0-1&t=oipPWJ7XlMORpJBY-1)
- **Design System & Motion System:** [`DESIGN.md`](./DESIGN.md)
- **Đặc tả kiến trúc, ERD 6 bảng, JSON Schema & REST API:** [`SPEC.md`](./SPEC.md)
- **Quy chuẩn kỹ thuật & quy trình TDD:** [`AGENTS.md`](./AGENTS.md)
- **Bộ 9 màn hình HTML tham chiếu gốc:** [`docs/stitch/`](./docs/stitch/)

---

## 2. Tech Stack

| Phân hệ | Công nghệ & Thư viện |
|---|---|
| **Backend** | Java 21 LTS, Spring Boot 3.4, Spring Security 6 (Stateless JWT), Spring Data JPA, Flyway, SpringDoc OpenAPI 2 (Swagger UI), Maven Wrapper |
| **Frontend** | Next.js 15 (App Router), React 19, TypeScript (`strict: true`), Tailwind CSS, Framer Motion, Lenis, Recharts, Lucide React |
| **Database** | PostgreSQL 16 (quản lý schema qua Flyway `ddl-auto: validate`) |
| **Testing** | JUnit 5, Spring MockMvc, AssertJ, H2 (PostgreSQL compatibility mode) |
| **Infra** | Docker & Docker Compose |

---

## 3. Kiến Trúc Monorepo

```text
english-essay-grader/
├── AGENTS.md                 # Quy chuẩn kỹ thuật, bảo mật và luật TDD bắt buộc
├── DESIGN.md                 # Hệ thống thiết kế Editorial Precision & Motion System
├── SPEC.md                   # Đặc tả ERD 6 bảng, JSON Schema, Quota và lộ trình API
├── README.md                 # Tổng quan dự án, hướng dẫn cài đặt và tiến độ
├── docker-compose.yml        # Cấu hình container PostgreSQL 16 (cổng 5432)
├── .env.example              # Mẫu cấu hình biến môi trường
├── .gitignore                # Quy tắc loại trừ file build, môi trường và thư viện
├── docs/
│   └── stitch/               # 9 giao diện HTML chuẩn gốc đồng bộ từ thiết kế
├── backend/                  # Spring Boot 3 REST API & Flyway migrations
└── frontend/                 # Next.js App Router Web Application
```

---

## 4. Hướng Dẫn Chạy Local

### Yêu cầu môi trường
- **JDK 21** trở lên
- **Node.js 20** trở lên và **npm**
- **Docker Desktop** (để chạy PostgreSQL 16)

### Bước 1: Khởi chạy Cơ sở dữ liệu (PostgreSQL 16)

Từ thư mục gốc của repository:

```bash
cp .env.example .env
docker compose up -d
```

*(Trên Windows PowerShell có thể dùng `Copy-Item .env.example .env`).*

### Bước 2: Khởi chạy Backend (`http://localhost:8080`)

```bash
cd backend
```

- **Windows PowerShell:**
  ```powershell
  $env:POSTGRES_PASSWORD="bandcraft_local_dev"
  .\mvnw.cmd spring-boot:run
  ```
- **macOS / Linux:**
  ```bash
  POSTGRES_PASSWORD=bandcraft_local_dev ./mvnw spring-boot:run
  ```

Các đường dẫn kiểm tra Backend:
- Health Check: `http://localhost:8080/api/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Chạy bộ kiểm thử tự động: `./mvnw test` (hoặc `.\mvnw.cmd test` trên Windows)

### Bước 3: Khởi chạy Frontend (`http://localhost:3000`)

Mở một cửa sổ terminal mới:

```bash
cd frontend
npm install
npm run dev
```

- Truy cập ứng dụng tại: `http://localhost:3000`
- Kiểm tra build production: `npm run build`

---

## 5. Tiến Độ Triển Khai (6 Chặng)

| Chặng | Nội dung triển khai | Trạng thái |
|---|---|---|
| **Chặng 1** | Khởi tạo Monorepo, đồng bộ 9 màn hình thiết kế & Design System, lập đặc tả (`AGENTS.md`, `SPEC.md`, `DESIGN.md`), tạo Flyway `V1__init_schema.sql` (6 bảng) và dựng khung Backend/Frontend kèm Motion primitives | **Done** |
| **Chặng 2** | F01 Xác thực người dùng (Spring Security + JWT: đăng ký, đăng nhập, đăng xuất) và F02 Hồ sơ cá nhân + Mục tiêu Band (`4.0`–`9.0` bước `0.5`, Flyway `V2__add_user_profile_columns.sql`, `/login`, `/settings`) theo quy trình TDD | **Done** |
| **Chặng 3A** | F03 Thư viện 20+ đề IELTS Writing Task 2 kèm gợi ý từ vựng Band 8.0+ & tạo đề tùy chỉnh (`/prompts`), F04 Không gian viết bài Writing Studio (`/studio`: đếm từ/đoạn real-time, đồng hồ đếm ngược 40:00, auto-save nháp 2 lớp vào PostgreSQL, bảo mật IDOR, Flyway `V3__prompts_seed_and_drafts.sql`) theo quy trình TDD | **Done** |
| **Chặng 3B** | F05 Lõi AI Chấm bài viết theo Dữ liệu Chuẩn — IELTS Task 2 (`0.0`–`9.0`) & VSTEP MOET (`0.0`–`10.0`, Thông tư 01/2014/TT-BGDĐT) Rubric Grounding + 6 Anchor Essays hiệu chuẩn trong DB (Flyway `V4__rubrics_anchors_and_grading.sql`), Backend tự xác thực & làm tròn điểm `0.5` + quy đổi CEFR/VSTEP, chuỗi failover Gemini Interactions API, ghi log token/latency và màn hình kết quả 60/40 (`/essays/[id]`) theo quy trình TDD | **Done** |
| **Chặng 4A** | Chú thích lỗi tương tác 3 màu (Inline Semantic Highlights), luồng sửa bài & chấm lại đa phiên bản (`v1 -> v2 -> v3`) và kho lưu trữ bài viết (`My Essays Archive`) | Pending |
| **Chặng 4B** | Kiểm soát Quota gói Free (2 lượt chấm/ngày, giới hạn 50–1000 từ), bảng điều khiển phân tích tiến độ (`Progress Analytics`), xuất báo cáo PDF và luồng nâng cấp gói Pro qua VietQR | Pending |
| **Chặng 5** | Trang quản trị hệ thống (`Admin Control Panel`), phân quyền `RBAC`, quản lý đề thi và duyệt giao dịch nâng cấp | Pending |
| **Chặng 6** | Kiểm thử tích hợp đầu-cuối (E2E), rà soát bảo mật, tối ưu hiệu năng và hoàn thiện đóng gói triển khai | Pending |
