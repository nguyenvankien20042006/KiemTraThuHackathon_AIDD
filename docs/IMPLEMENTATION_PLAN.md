# PawCare Clinic – Step-by-Step Implementation Plan

## Step 1: Baseline & Documentation (Commit 1 & Commit 2)
- Initialize Git repository in `starter-kit/` and create clean baseline commit (`chore: initial starter-kit baseline`).
- Author `AGENTS.md`, `docs/SPECIFICATION.md`, and `docs/IMPLEMENTATION_PLAN.md`.
- **Verification:** `git status` shows `.env` ignored; `git log --oneline` shows baseline + docs commits.

## Step 2: Database Schema & Backend Core (Problem 1, 2, 3)
- Extend `pawcare-clinic/database/init.sql` with new columns on `stays` (`reschedule_count`, `total_fee`, `loyalty_code`, `discount`, `final_amount`) and `reschedule_logs` table while keeping all 9 seed stays intact.
- Implement Backend packages under `com.pawcare`:
  - `entity`: `KennelType`, `StayStatus`, `Stay`, `RescheduleLog`
  - `repository`: `StayRepository`, `RescheduleLogRepository`
  - `dto`: `CreateStayRequest`, `RescheduleStayRequest`, `CompleteStayRequest`, `StayResponse`, `RescheduleLogResponse`, `RescheduleResponse`, `DailyReportResponse`, `KennelCapacitySummary`, `ErrorResponse`
  - `exception`: `ApiException`, `GlobalExceptionHandler`
  - `service`: `TodayProvider`, `DateValidation`, `StayService`, `ReportService`
  - `controller`: `StayController`, `ReportController`
- Add JUnit 5 tests in `src/test/java/com/pawcare` covering business logic, strict calendar date validation, fee tiers, `PAW10` cap/eligibility, capacity separation, and error codes (`400`, `404`, `409`).
- **Verification:** `gradle test` compiles and passes all tests cleanly.

## Step 3: Frontend React Integration & Build
- Update `pawcare-clinic/frontend/src/App.jsx` and `styles.css`:
  - Problem 1: Fetch/filter stays (`petName`, `status`), create stay form with real API & error banner, cancel stay action.
  - Problem 2: Reschedule form/modal for `BOOKED` stays + interactive Reschedule History viewer per stay showing old/new date, `daysBefore`, fee, performed date.
  - Problem 3: Complete stay action with optional `loyaltyCode` input (`PAW10`), display discount & `finalAmount`, and Daily Capacity & Revenue Report panel (`SMALL`/`LARGE` capacity + 4 revenue totals + completed count).
- **Verification:** `npm install` and `npm run build` succeed with 0 errors.

## Step 4: Live End-to-End Verification & `sample-agent.diff` Review
- Reset `pawcare_db` with `database/init.sql`, start Spring Boot (`PAWCARE_TODAY=2026-12-20`) and Vite (`5173`).
- Execute real HTTP requests and browser UI interactions covering all success and boundary failure scenarios for Problems 1, 2, and 3; verify MySQL persistence across page reload and zero console errors.
- Record real inputs/outputs, `sample-agent.diff` critique (3 errors), `git diff --stat`, `git log --oneline`, `git status`, and `npm run build` output into `submission.md`.
- **Verification:** Re-verify `git status` clean, `.env` never opened/committed, push to GitHub.
