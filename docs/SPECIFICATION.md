# PawCare Clinic – Requirements Clarification, Edge Cases & Scope

## 1. System Baseline & Seed Data
- **Default `TODAY`:** `2026-12-20` (injected from env `PAWCARE_TODAY`).
- **Pricing:**
  - `SMALL`: `200,000 VND / night`
  - `LARGE`: `250,000 VND / night`
- **Kennel Capacity:** Maximum `4` `BOOKED` stays per `checkInDate` **per `kennelType`** (`SMALL` and `LARGE` tracked independently).
- **Seed Data (`database/init.sql`):**
  - `#1` Milo (`SMALL`, `2026-12-25`, 2 nights, `400,000`, `BOOKED`)
  - `#2` Bong (`SMALL`, `2026-12-22`, 3 nights, `600,000`, `BOOKED`)
  - `#3` Lucky (`LARGE`, `2026-12-20`, 2 nights, `500,000`, `BOOKED`)
  - `#4` Kiki (`SMALL`, `2026-12-28`, 1 night, `200,000`, `CANCELLED`)
  - `#5` Max (`LARGE`, `2026-12-15`, 2 nights, `500,000`, `COMPLETED`)
  - `#6–#9` Su, Bi, Na, Xoai (`SMALL`, `2026-12-26`, 1 night, `200,000`, `BOOKED`) -> `2026-12-26` `SMALL` capacity is `4/4` (full), `LARGE` is `0/4` (4 available).

---

## 2. Database Schema Design (MySQL 8)

### Table `stays`
| Column | Type | Constraints / Default | Purpose |
|---|---|---|---|
| `id` | `BIGINT` | `AUTO_INCREMENT PRIMARY KEY` | Stay ID |
| `pet_name` | `VARCHAR(100)` | `NOT NULL` | Pet name |
| `owner_name` | `VARCHAR(100)` | `NOT NULL` | Owner name |
| `kennel_type` | `VARCHAR(10)` | `NOT NULL` | `SMALL` or `LARGE` |
| `check_in_date` | `DATE` | `NOT NULL` | Check-in date (`YYYY-MM-DD`) |
| `nights` | `INT` | `NOT NULL` | Number of nights (`1..30`) |
| `total_price` | `INT` | `NOT NULL` | `pricePerNight * nights` |
| `status` | `VARCHAR(20)` | `NOT NULL DEFAULT 'BOOKED'` | `BOOKED`, `CANCELLED`, `COMPLETED` |
| `reschedule_count` | `INT` | `NOT NULL DEFAULT 0` | Number of reschedules (`0..2`) |
| `total_fee` | `INT` | `NOT NULL DEFAULT 0` | Accumulated reschedule fees |
| `loyalty_code` | `VARCHAR(50)` | `NULL` | Applied promo code (`PAW10` or null) |
| `discount` | `INT` | `NOT NULL DEFAULT 0` | Discount amount in VND |
| `final_amount` | `INT` | `NULL` | `totalPrice + totalFee - discount` on completion |

### Table `reschedule_logs`
| Column | Type | Constraints / Default | Purpose |
|---|---|---|---|
| `id` | `BIGINT` | `AUTO_INCREMENT PRIMARY KEY` | Log ID |
| `stay_id` | `BIGINT` | `NOT NULL, FK -> stays(id)` | Related stay |
| `old_date` | `DATE` | `NOT NULL` | Previous `check_in_date` |
| `new_date` | `DATE` | `NOT NULL` | New `check_in_date` |
| `days_before` | `BIGINT` | `NOT NULL` | `DAYS.between(TODAY, old_date)` |
| `fee` | `INT` | `NOT NULL` | Fee for this reschedule |
| `performed_date` | `DATE` | `NOT NULL` | System `TODAY` when rescheduled |

---

## 3. API Contracts & Edge Cases

### Problem 1: Core Stay Management
1. **List & Filter Stays (`GET /api/stays?petName=...&status=...`)**
   - Sorted by `id ASC`.
   - `petName`: trim leading/trailing whitespace, case-insensitive substring match (`" milo "` -> matches `"Milo"`). Blank after trim = no name filter.
   - `status`: optional. If non-blank after trim, must belong to `{BOOKED, CANCELLED, COMPLETED}` (case-normalized). Invalid value -> `400 { "error": "..." }`.
2. **Create Stay (`POST /api/stays`)**
   - Body: `{ petName, ownerName, kennelType, checkInDate, nights }`.
   - Edge cases:
     - Blank `petName` or `ownerName` -> `400`.
     - Invalid/missing `kennelType` (not `SMALL`/`LARGE`) -> `400`.
     - Invalid format or non-existent calendar date (e.g., `2026-02-31`) -> `400`.
     - `checkInDate < TODAY` -> `400`.
     - `nights < 1` or `nights > 30` or non-integer -> `400`.
     - `count(BOOKED, kennelType, checkInDate) >= 4` -> `409`.
   - Success: `201 Created`, `totalPrice = (SMALL ? 200000 : 250000) * nights`, `status = BOOKED`.
3. **Cancel Stay (`POST /api/stays/{id}/cancel`)**
   - Stay not found -> `404`.
   - Status is `CANCELLED` or `COMPLETED` -> `409`.
   - Success: `200 OK`, keeps row in MySQL, updates `status = CANCELLED`.

### Problem 2: Reschedule & History
1. **Reschedule Stay (`POST /api/stays/{id}/reschedule`)**
   - Body: `{ newDate: "YYYY-MM-DD" }`.
   - Validation & Edge cases:
     - Invalid/missing/non-calendar `newDate` -> `400`.
     - Stay not found -> `404`.
     - `status != BOOKED` (`CANCELLED`/`COMPLETED`) -> `409`.
     - `newDate.equals(stay.checkInDate)` -> `400`.
     - `newDate.isBefore(TODAY)` -> `400`.
     - `daysBefore = DAYS.between(TODAY, stay.checkInDate) < 0` (already overdue) -> `409`.
     - `rescheduleCount >= 2` -> `409`.
     - `count(BOOKED, stay.kennelType, newDate) >= 4` -> `409`.
   - Fee tiers (based on `daysBefore = DAYS.between(TODAY, oldCheckInDate)`):
     - `daysBefore >= 3`: `0`
     - `daysBefore == 1 || daysBefore == 2`: `Math.round(totalPrice * 0.15)`
     - `daysBefore == 0`: `Math.round(totalPrice * 0.30)`
   - Persistence & Response (`200 OK`):
     - Updates `checkInDate = newDate`, `rescheduleCount += 1`, `totalFee += fee`.
     - Inserts record into `reschedule_logs`.
     - Returns `{ stay, fee, history }` where `history` lists all logs for `stay.id` ordered by `id ASC`.
2. **Get Reschedule History (`GET /api/stays/{id}/reschedules`)**
   - Stay not found -> `404`.
   - Returns list of `RescheduleLog` for `id` ordered by `id ASC` (`200 OK`).

### Problem 3: Complete Stay & Daily Report
1. **Complete Stay (`POST /api/stays/{id}/complete`)**
   - Body (optional): `{ loyaltyCode: "..." }`.
   - Edge cases:
     - Stay not found -> `404`.
     - `status != BOOKED` -> `409`.
     - `loyaltyCode` trimmed: if null/empty -> `discount = 0`, `loyaltyCode = null`.
     - If `"PAW10"`:
       - `nights < 2` -> `400`.
       - `nights >= 2` -> `discount = Math.min(100000, Math.round(totalPrice * 0.10))`.
     - Any other non-empty code -> `400`.
   - Calculation: `finalAmount = totalPrice + totalFee - discount`.
   - Updates `status = COMPLETED`, persists `loyaltyCode`, `discount`, `finalAmount`, returns `200 OK`.
   - Subsequent cancel/reschedule/complete on `COMPLETED` stay -> `409`.
2. **Daily Report (`GET /api/reports/daily?date=YYYY-MM-DD`)**
   - Missing or invalid `date` -> `400`.
   - Capacity (all `BOOKED` stays with `checkInDate == date`):
     - `smallUsed`, `smallRemaining = max(0, 4 - smallUsed)`, `smallLimit = 4`
     - `largeUsed`, `largeRemaining = max(0, 4 - largeUsed)`, `largeLimit = 4`
   - Revenue (all `COMPLETED` stays with `checkInDate == date`):
     - `completedCount`
     - `totalPrice` (base revenue)
     - `totalFee` (reschedule fees)
     - `totalDiscount` (discounts)
     - `totalFinalAmount` (net collected revenue)

---

## 4. Explicit Out-of-Scope Boundaries
- Authentication, user accounts, and role-based access control (internal clinic tool).
- Multi-night overlapping kennel occupancy matrix (capacity is explicitly defined per `checkInDate` and `kennelType`).
- Automated email/SMS notifications or payment gateway integration.
- Editing `sample-agent.diff` or modifying `.env` values/tracking `.env` in Git.
- Changing the default `PAWCARE_TODAY=2026-12-20` baseline.
