# PawCare Clinic – Project Conventions for AI Agents

This file defines mandatory, verifiable rules for any AI coding agent working in `starter-kit/`.

## 1. Tech Stack & Runtime Ports
- **Backend:** Java 17+, Spring Boot 3.3.5 (Gradle), Spring Data JPA, MySQL 8 (`port 8080`).
- **Frontend:** React 18 + Vite 5 (`port 5173`, proxying `/api` to `http://localhost:8080`).
- **System Date (`TODAY`):** Must be read from `pawcare.today` (`${PAWCARE_TODAY:2026-12-20}`) via a central date provider (`TodayProvider`). Never hardcode `LocalDate.now()` or `"2026-12-20"` inside business services.

## 2. Security & Protected Files
- **NEVER** read, open, print, log, or commit `pawcare-clinic/.env`.
- **NEVER** modify `sample-agent.diff`.
- **NEVER** commit `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, `frontend/dist/`, or IDE metadata.

## 3. Naming & Code Structure Conventions
- All new file names, Java classes, methods, variables, JSON fields, and MySQL table/column names must be in meaningful **English** (`Stay`, `RescheduleLog`, `StayStatus`, `KennelType`, `pet_name`, `reschedule_count`, etc.).
- Keep Spring Boot layers cleanly separated:
  - `entity`: JPA entities (`Stay`, `RescheduleLog`) and enums (`StayStatus`, `KennelType`).
  - `repository`: Spring Data JPA interfaces (`StayRepository`, `RescheduleLogRepository`).
  - `dto`: Explicit request/response records or classes; never expose raw JPA entities directly as request payloads.
  - `exception`: `ApiException` with `HttpStatus` + `GlobalExceptionHandler` returning `{ "error": "<message>" }`.
  - `service`: Business rules & `@Transactional` boundaries (`StayService`, `ReportService`, `DateUtils`, `TodayProvider`).
  - `controller`: Thin REST controllers (`StayController`, `ReportController`, `HealthController`).

## 4. API & Validation Rules (Verifiable)
- **Error Payload Contract:** Every 4xx error (`400`, `404`, `409`) must return JSON with key `"error"`: `{ "error": "..." }`.
- **HTTP Methods:** Use `GET`, `POST`, `PUT`, `DELETE` only (matching `CorsConfig.java`, which does not enable `PATCH`).
- **Strict Date Parsing:** Parse all `YYYY-MM-DD` date inputs with `DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)`. Calendar-invalid dates (e.g., `2026-02-31`, `2026-02-29`) must return `400`.
- **Input Normalization:** Trim string inputs (`petName`, `ownerName`, `status`, `kennelType`, `loyaltyCode`) before validation and matching. Reject blank strings where required with `400`.
- **HTTP Status Semantics:**
  - `400 Bad Request`: invalid/missing fields, invalid enum value, malformed or invalid calendar date, `nights` outside `[1, 30]`, `checkInDate < TODAY`, `newDate == oldDate`, `newDate < TODAY`, invalid `loyaltyCode`, or `"PAW10"` on `< 2` nights.
  - `404 Not Found`: stay `id` does not exist.
  - `409 Conflict`: capacity full (`>= 4` `BOOKED` stays for same `kennelType` and `checkInDate`), invalid state transition (`status != BOOKED` for cancel/reschedule/complete), `rescheduleCount >= 2`, or rescheduling when `TODAY > checkInDate` (`daysBefore < 0`).

## 5. Verification Gate Before Claiming Completion
1. Backend compiles and unit/integration tests pass (`gradle test`).
2. Frontend compiles with zero errors (`npm run build`).
3. Live verification against MySQL (`pawcare_db` reset via `database/init.sql`), Spring Boot (`PAWCARE_TODAY=2026-12-20`), and React UI (`http://localhost:5173`) covers all success and boundary error cases.
4. `git status` is clean, `git diff --stat` contains no out-of-scope changes, and no secret or build artifact is tracked.
