# Kế hoạch triển khai PawCare Clinic (`docs/plan.md`)

**Spec:** `docs/spec.md`
**Conventions:** `AGENTS.md`

---

### Task 1: Tầng nền tảng Backend (Entity, Repository, Exception, CORS)
**Files:**
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/entity/Stay.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/entity/RescheduleLog.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/repository/StayRepository.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/repository/RescheduleLogRepository.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/exception/ApiException.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/exception/GlobalExceptionHandler.java`
- Modify: `pawcare-clinic/backend/src/main/java/com/pawcare/config/CorsConfig.java`

**Interfaces:**
- Produces: JPA entities `Stay`, `RescheduleLog`; repositories `StayRepository`, `RescheduleLogRepository`; unified `{ "error": "..." }` error handler.

**Verification:**
- Run: `cd pawcare-clinic/backend; .\gradlew.bat compileJava`
- Expected: `BUILD SUCCESSFUL` (mã thoát 0).

---

### Task 2: Vấn đề 1 — Quản lý đơn cốt lõi (Backend + React UI)
**Files:**
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/dto/CreateStayRequest.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/service/StayService.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/controller/StayController.java`
- Modify: `pawcare-clinic/frontend/src/App.jsx`

**Interfaces:**
- Consumes: `Stay`, `StayRepository`, `ApiException` (Task 1).
- Produces: `GET /api/stays`, `POST /api/stays`, `POST /api/stays/{id}/cancel` và giao diện React xem/lọc/tạo/huỷ đơn.

**Verification:**
- Run: `GET /api/stays?petName=%20milo%20` → Expected: HTTP `200`, trả đơn `#1 Milo`.
- Run: `GET /api/stays?status=INVALID` → Expected: HTTP `400` `{ "error": "..." }`.
- Run: `POST /api/stays` (SMALL, `2026-12-26`, 1 đêm) → Expected: HTTP `409` (đầy 4 chỗ).
- Run: `POST /api/stays/4/cancel` → Expected: HTTP `409`; `POST /api/stays/999/cancel` → HTTP `404`.
- Run: `POST /api/stays/1/cancel` → Expected: HTTP `200`, `status = CANCELLED`, dòng vẫn còn trong MySQL.

---

### Task 3: Vấn đề 2 — Đổi ngày nhận chuồng có phí & Lịch sử đổi lịch (Backend + React UI)
**Files:**
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/dto/RescheduleRequest.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/dto/RescheduleResponse.java`
- Modify: `pawcare-clinic/backend/src/main/java/com/pawcare/service/StayService.java`
- Modify: `pawcare-clinic/backend/src/main/java/com/pawcare/controller/StayController.java`
- Modify: `pawcare-clinic/frontend/src/App.jsx`

**Interfaces:**
- Consumes: `RescheduleLog`, `RescheduleLogRepository` (Task 1); `StayService`, `StayController` (Task 2).
- Produces: `POST /api/stays/{id}/reschedule`, `GET /api/stays/{id}/reschedules` và thao tác đổi ngày + xem lịch sử trên React UI.

**Verification:**
- Run: `POST /api/stays/1/reschedule` (`2026-12-28`) → Expected: HTTP `200`, `fee = 0`, `rescheduleCount = 1`.
- Run: `POST /api/stays/2/reschedule` (`2026-12-29`) → Expected: HTTP `200`, `fee = 90000` (15%).
- Run: `POST /api/stays/3/reschedule` (`2026-12-26`) → Expected: HTTP `200`, `fee = 150000` (30%, LARGE vẫn còn chỗ ngày `2026-12-26`).
- Run: đổi lần thứ 3 cho cùng một đơn → Expected: HTTP `409`.
- Run: đổi `SMALL` sang `2026-12-26` → Expected: HTTP `409`; ngày sai `2026-02-31` hoặc `< 2026-12-20` → HTTP `400`.

---

### Task 4: Vấn đề 3 — Hoàn tất đơn (`PAW10`), Báo cáo ngày & Build React
**Files:**
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/dto/CompleteStayRequest.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/dto/DailyReportResponse.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/service/ReportService.java`
- Create: `pawcare-clinic/backend/src/main/java/com/pawcare/controller/ReportController.java`
- Modify: `pawcare-clinic/backend/src/main/java/com/pawcare/service/StayService.java`
- Modify: `pawcare-clinic/backend/src/main/java/com/pawcare/controller/StayController.java`
- Modify: `pawcare-clinic/frontend/src/App.jsx`
- Modify: `pawcare-clinic/frontend/src/styles.css`

**Interfaces:**
- Consumes: `Stay`, `StayRepository` (Task 1); `StayService` (Task 2, Task 3).
- Produces: `POST /api/stays/{id}/complete`, `GET /api/reports/daily?date=YYYY-MM-DD`, giao diện hoàn tất đơn + báo cáo ngày trên React.

**Verification:**
- Run: `POST /api/stays/2/complete` (`loyaltyCode: "PAW10"`) → Expected: HTTP `200`, `discount = 60000`, `finalAmount = totalPrice + totalFee - 60000`, `status = COMPLETED`.
- Run: `POST /api/stays/6/complete` (`loyaltyCode: "PAW10"`, 1 đêm) → Expected: HTTP `400`.
- Run: `GET /api/reports/daily?date=2026-12-26` → Expected: HTTP `200`, `SMALL used = 4, available = 0`.
- Run: `GET /api/reports/daily?date=invalid` → Expected: HTTP `400`.
- Run: `cd pawcare-clinic/frontend; npm run build` → Expected: build thành công, mã thoát 0.

---

### Task 5: Vấn đề 4 — Phản biện `sample-agent.diff` & Hoàn thiện `submission.md`
**Files:**
- Modify: `submission.md`

**Interfaces:**
- Consumes: `sample-agent.diff` (chỉ đọc), kết quả chạy thật trên dữ liệu sạch từ `init.sql` (Task 2–4), `git log --oneline`, `git diff --stat`, `git status`, `npm run build`.
- Produces: `submission.md` đầy đủ 6 mục với bằng chứng chạy thực tế khớp 100%.

**Verification:**
- Run: `git status --short` → Expected: sạch, không có `.env`, `build/`, `.gradle/`, `node_modules/`.
- Run: `git diff 05b9d3d -- sample-agent.diff` → Expected: không in gì (`sample-agent.diff` nguyên vẹn).
