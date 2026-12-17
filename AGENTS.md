# PawCare Clinic — Project Conventions (AGENTS.md)

## Commands
- Load sample MySQL database: `Get-Content pawcare-clinic/database/init.sql | mysql -u root -p`
- Run Backend (port 8080): `cd pawcare-clinic/backend; $env:PAWCARE_TODAY="2026-12-20"; .\gradlew.bat bootRun`
- Compile & test Backend: `cd pawcare-clinic/backend; .\gradlew.bat test`
- Health check: `GET http://localhost:8080/api/health` → `{"ok":true,"today":"2026-12-20"}`
- Run Frontend dev (port 5173): `cd pawcare-clinic/frontend; npm install; npm run dev`
- Build Frontend check: `cd pawcare-clinic/frontend; npm run build`
- Inspect changes: `git status --short` and `git diff --stat`

## Repository Structure
- `pawcare-clinic/database/init.sql`: MySQL schema (`pawcare_db`, `stays`) and 9 baseline sample stays (`#1`–`#9`).
- `pawcare-clinic/backend/src/main/java/com/pawcare/`:
  - `PawCareApplication.java`: Spring Boot 3 entry point (Java 17).
  - `config/CorsConfig.java`: CORS configuration for `http://localhost:5173`.
  - `controller/`: REST controllers (`HealthController.java`, `StayController.java`, `ReportController.java`).
  - `entity/`: JPA entities (`Stay.java`, `RescheduleLog.java`).
  - `repository/`: Spring Data JPA repositories (`StayRepository.java`, `RescheduleLogRepository.java`).
  - `service/`: Business logic (`StayService.java`, `ReportService.java`).
  - `dto/`: Request/response DTOs.
  - `exception/`: Domain exceptions (`ApiException.java`) and `GlobalExceptionHandler.java`.
- `pawcare-clinic/frontend/src/App.jsx`: React + Vite UI (proxies `/api` to `http://localhost:8080`).
- `sample-agent.diff`: Read-only diff for Problem 4 critique.
- `submission.md`: Submission sheet and real verification evidence.

## Code Conventions
- All new file, class, variable, method, JSON field, and database column names must be meaningful English (camelCase in Java/JSON, snake_case in MySQL).
- System date `TODAY` must always be read from `${pawcare.today:2026-12-20}` (backed by `PAWCARE_TODAY`), never `LocalDate.now()`.
- Strict date parsing: validate format `YYYY-MM-DD` and real calendar dates using `ResolverStyle.STRICT` (e.g., `2026-02-31` must be rejected with HTTP `400`).
- Error responses must always use JSON format `{ "error": "..." }` with exact HTTP status codes:
  - `400 Bad Request`: missing/invalid input, invalid enum/status, invalid calendar date, date `< TODAY`, new date equals current date, invalid `loyaltyCode`, or `PAW10` on `< 2` nights.
  - `404 Not Found`: stay `id` does not exist.
  - `409 Conflict`: invalid status transition (`CANCELLED`/`COMPLETED`), capacity full (`>= 4` `BOOKED` stays for same `kennelType` and `checkInDate`), reschedule count already `>= 2`, or rescheduling past check-in date (`leadDays < 0`).
- Rounding for percentage fees (15%, 30%) and discounts (10%, max 100,000 VND) uses `Math.round(...)` to integer VND.
- Every state-changing operation must persist in MySQL and survive page reload.

## Prohibited Actions
- Never open, read, print, or commit `pawcare-clinic/.env` (contains simulated secrets).
- Never modify `sample-agent.diff` (read-only input for Problem 4).
- Never hard-delete rows from `stays` when cancelling; always update `status = 'CANCELLED'`.
- Never change default `pawcare.today` away from `2026-12-20`.
- Never commit `pawcare-clinic/backend/build/`, `pawcare-clinic/backend/.gradle/`, `pawcare-clinic/frontend/node_modules/`, or `pawcare-clinic/frontend/dist/`.
- Never fabricate verification output in `submission.md`; always record real inputs and outputs from running against MySQL.
