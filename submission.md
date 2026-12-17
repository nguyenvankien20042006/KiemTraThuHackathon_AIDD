# PHIẾU NỘP BÀI – HACKATHON 01 (150 PHÚT)

- **Mã đề:** 01
- **Họ và tên:** Nguyễn Văn Kiên
- **Lớp:** HN_KS24_CNTT2
- **Link repository GitHub:** https://github.com/nguyenvankien20042006/KiemTraThuHackathon_AIDD
- **Hệ điều hành:** Windows
- **Phiên bản Java, Gradle, Node:** Java 17.0.12 (LTS), Gradle 8.10.2, Node.js v24.22.1

---

## 1. Tóm tắt quy trình AI-Driven & Tài liệu trong repository
Liệt kê đường dẫn các tệp quy ước, phân tích/đặc tả và kế hoạch bạn đã tạo trong repository:

```text
- AGENTS.md: Quy ước dự án cho agent (tech stack, cổng 8080/5173, PAWCARE_TODAY=2026-12-20,
  cấm đọc/commit .env, cấm sửa sample-agent.diff, đặt tên tiếng Anh, chuẩn lỗi {"error":"..."},
  parse ngày strict YYYY-MM-DD, mã HTTP 400/404/409 và cổng kiểm chứng trước khi hoàn tất).
- docs/SPECIFICATION.md: Làm rõ yêu cầu nghiệp vụ, schema bảng stays & reschedule_logs,
  hợp đồng API Vấn đề 1-3, toàn bộ trường hợp biên và phạm vi không làm (Out-of-Scope).
- docs/IMPLEMENTATION_PLAN.md: Kế hoạch chia 4 bước gắn với từng commit và tiêu chí kiểm chứng.
```

---

## 2. Bằng chứng chạy thật – Vấn đề 1 (Quản lý đơn cốt lõi: Danh sách, Lọc, Tạo đơn, Huỷ đơn)
Dán đầu vào và kết quả chạy thực tế (cả ca thành công lẫn ca lỗi biên như tìm `" milo "`, trạng thái sai, đầy 4 chuồng, huỷ đơn đã huỷ):

```text
=== Health Check ===
REQUEST: GET /api/health
STATUS: 200
RESPONSE: {"today":"2026-12-20","ok":true}

=== 1.1 List all stays ===
REQUEST: GET /api/stays
STATUS: 200
RESPONSE: [{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-25","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null},{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-22","nights":3,"totalPrice":600000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null},{"id":3,"petName":"Lucky","ownerName":"Le Thu Ha","kennelType":"LARGE","checkInDate":"2026-12-20","nights":2,"totalPrice":500000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null},{"id":4,"petName":"Kiki","ownerName":"Pham Gia Huy","kennelType":"SMALL","checkInDate":"2026-12-28","nights":1,"totalPrice":200000,"status":"CANCELLED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null},{"id":5,"petName":"Max","ownerName":"Do Hai Nam","kennelType":"LARGE","checkInDate":"2026-12-15","nights":2,"totalPrice":500000,"status":"COMPLETED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":500000},{"id":6,"petName":"Su","ownerName":"Vo Lan Chi","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1,"totalPrice":200000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null},{"id":7,"petName":"Bi","ownerName":"Hoang Duc Anh","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1,"totalPrice":200000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null},{"id":8,"petName":"Na","ownerName":"Bui Thanh Mai","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1,"totalPrice":200000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null},{"id":9,"petName":"Xoai","ownerName":"Dang Quang Vinh","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1,"totalPrice":200000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null}]

=== 1.2 Filter petName=' milo ' ===
REQUEST: GET /api/stays?petName=%20milo%20
STATUS: 200
RESPONSE: [{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-25","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null}]

=== 1.3 Filter status=BOOKED ===
REQUEST: GET /api/stays?status=BOOKED
STATUS: 200
RESPONSE: 7 stays (id: 1, 2, 3, 6, 7, 8, 9)

=== 1.4 Reject invalid status ===
REQUEST: GET /api/stays?status=INVALID
STATUS: 400
RESPONSE: {"error":"status must be BOOKED, CANCELLED, or COMPLETED"}

=== 1.5 Create valid stay (LARGE, 3 nights) ===
REQUEST: POST /api/stays
BODY: {"petName":"Rex","ownerName":"Nguyen Van A","kennelType":"LARGE","checkInDate":"2026-12-24","nights":3}
STATUS: 201
RESPONSE: {"id":10,"petName":"Rex","ownerName":"Nguyen Van A","kennelType":"LARGE","checkInDate":"2026-12-24","nights":3,"totalPrice":750000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null}

=== 1.6 Reject invalid calendar date 2026-02-31 ===
REQUEST: POST /api/stays
BODY: {"petName":"Tom","ownerName":"Lan","kennelType":"SMALL","checkInDate":"2026-02-31","nights":2}
STATUS: 400
RESPONSE: {"error":"checkInDate must be a valid calendar date in YYYY-MM-DD format"}

=== 1.7 Reject past date 2026-12-19 ===
REQUEST: POST /api/stays
BODY: {"petName":"Tom","ownerName":"Lan","kennelType":"SMALL","checkInDate":"2026-12-19","nights":2}
STATUS: 400
RESPONSE: {"error":"checkInDate cannot be before system date 2026-12-20"}

=== 1.8 Reject nights=31 ===
REQUEST: POST /api/stays
BODY: {"petName":"Tom","ownerName":"Lan","kennelType":"SMALL","checkInDate":"2026-12-24","nights":31}
STATUS: 400
RESPONSE: {"error":"nights must be an integer between 1 and 30"}

=== 1.9 Reject full SMALL capacity on 2026-12-26 ===
REQUEST: POST /api/stays
BODY: {"petName":"Mun","ownerName":"Hoa","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1}
STATUS: 409
RESPONSE: {"error":"SMALL kennels are at full capacity (4/4) on 2026-12-26"}

=== 1.10 Cancel stay #10 (Rex) ===
REQUEST: POST /api/stays/10/cancel
STATUS: 200
RESPONSE: {"id":10,"petName":"Rex","ownerName":"Nguyen Van A","kennelType":"LARGE","checkInDate":"2026-12-24","nights":3,"totalPrice":750000,"status":"CANCELLED","rescheduleCount":0,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null}

=== 1.11 Reject cancel already CANCELLED (#10) ===
REQUEST: POST /api/stays/10/cancel
STATUS: 409
RESPONSE: {"error":"Only BOOKED stays can be cancelled"}

=== 1.12 Reject cancel COMPLETED (#5) ===
REQUEST: POST /api/stays/5/cancel
STATUS: 409
RESPONSE: {"error":"Only BOOKED stays can be cancelled"}

=== 1.13 Reject cancel non-existent (#999) ===
REQUEST: POST /api/stays/999/cancel
STATUS: 404
RESPONSE: {"error":"Stay not found: 999"}
```

---

## 3. Bằng chứng chạy thật – Vấn đề 2 (Đổi ngày nhận chuồng & Lịch sử đổi lịch)
Dán đầu vào và kết quả chạy thực tế (phí 0%, phí 15%, phí 30%, chặn lần 3, chặn đầy 4 chỗ cùng loại, lịch sử đổi):

```text
=== 2.1 Reschedule #1 Milo >=3 days (0% fee) ===
REQUEST: POST /api/stays/1/reschedule
BODY: {"newDate":"2026-12-27"}
STATUS: 200
RESPONSE: {"stay":{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-27","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":1,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null},"fee":0,"history":[{"id":1,"stayId":1,"oldDate":"2026-12-25","newDate":"2026-12-27","daysBefore":5,"fee":0,"performedDate":"2026-12-20"}]}

=== 2.2 Reschedule #1 Milo 2nd time >=3 days (0% fee) ===
REQUEST: POST /api/stays/1/reschedule
BODY: {"newDate":"2026-12-29"}
STATUS: 200
RESPONSE: {"stay":{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-29","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":2,"totalFee":0,"loyaltyCode":null,"discount":0,"finalAmount":null},"fee":0,"history":[{"id":1,"stayId":1,"oldDate":"2026-12-25","newDate":"2026-12-27","daysBefore":5,"fee":0,"performedDate":"2026-12-20"},{"id":2,"stayId":1,"oldDate":"2026-12-27","newDate":"2026-12-29","daysBefore":7,"fee":0,"performedDate":"2026-12-20"}]}

=== 2.3 Reject #1 Milo 3rd reschedule (409) ===
REQUEST: POST /api/stays/1/reschedule
BODY: {"newDate":"2026-12-30"}
STATUS: 409
RESPONSE: {"error":"Maximum reschedule limit (2) reached"}

=== 2.4 Reschedule #2 Bong 1-2 days (15% fee = 90000) ===
REQUEST: POST /api/stays/2/reschedule
BODY: {"newDate":"2026-12-29"}
STATUS: 200
RESPONSE: {"stay":{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-29","nights":3,"totalPrice":600000,"status":"BOOKED","rescheduleCount":1,"totalFee":90000,"loyaltyCode":null,"discount":0,"finalAmount":null},"fee":90000,"history":[{"id":3,"stayId":2,"oldDate":"2026-12-22","newDate":"2026-12-29","daysBefore":2,"fee":90000,"performedDate":"2026-12-20"}]}

=== 2.5 Reschedule #3 Lucky LARGE 0 days (30% fee = 150000) to 2026-12-26 ===
REQUEST: POST /api/stays/3/reschedule
BODY: {"newDate":"2026-12-26"}
STATUS: 200
RESPONSE: {"stay":{"id":3,"petName":"Lucky","ownerName":"Le Thu Ha","kennelType":"LARGE","checkInDate":"2026-12-26","nights":2,"totalPrice":500000,"status":"BOOKED","rescheduleCount":1,"totalFee":150000,"loyaltyCode":null,"discount":0,"finalAmount":null},"fee":150000,"history":[{"id":4,"stayId":3,"oldDate":"2026-12-20","newDate":"2026-12-26","daysBefore":0,"fee":150000,"performedDate":"2026-12-20"}]}

=== 2.6-2.7 Reject reschedule SMALL (#11) to full 2026-12-26 (409) ===
REQUEST: POST /api/stays/11/reschedule
BODY: {"newDate":"2026-12-26"}
STATUS: 409
RESPONSE: {"error":"SMALL kennels are at full capacity (4/4) on 2026-12-26"}

=== 2.8 Reject reschedule same date (400) ===
REQUEST: POST /api/stays/6/reschedule
BODY: {"newDate":"2026-12-26"}
STATUS: 400
RESPONSE: {"error":"newDate must be different from current checkInDate"}

=== 2.9 Reject reschedule past date (400) ===
REQUEST: POST /api/stays/6/reschedule
BODY: {"newDate":"2026-12-19"}
STATUS: 400
RESPONSE: {"error":"newDate cannot be before system date 2026-12-20"}

=== 2.10 Reject reschedule CANCELLED stay #4 (409) ===
REQUEST: POST /api/stays/4/reschedule
BODY: {"newDate":"2026-12-29"}
STATUS: 409
RESPONSE: {"error":"Only BOOKED stays can be rescheduled"}

=== 2.12 Get persisted reschedule history for #1 Milo ===
REQUEST: GET /api/stays/1/reschedules
STATUS: 200
RESPONSE: [{"id":1,"stayId":1,"oldDate":"2026-12-25","newDate":"2026-12-27","daysBefore":5,"fee":0,"performedDate":"2026-12-20"},{"id":2,"stayId":1,"oldDate":"2026-12-27","newDate":"2026-12-29","daysBefore":7,"fee":0,"performedDate":"2026-12-20"}]

=== React UI Verification (http://localhost:5173) ===
- Bấm "Lịch sử" trên đơn #1 Milo hiển thị đủ 2 dòng lịch sử (2026-12-25 -> 2026-12-27 báo trước 5 ngày phí 0 VND; 2026-12-27 -> 2026-12-29 báo trước 7 ngày phí 0 VND). Reload trang dữ liệu MySQL vẫn giữ nguyên, 0 lỗi JS console.
```

---

## 4. Bằng chứng chạy thật – Vấn đề 3 (Hoàn tất đơn với PAW10 & Báo cáo theo ngày)
Dán đầu vào và kết quả chạy thực tế (hoàn tất đơn #2 có PAW10, từ chối mã sai/đơn 1 đêm, báo cáo ngày 2026-12-29 & 2026-12-26):

```text
=== 3.1 Complete #2 Bong with PAW10 (3 nights, totalPrice=600000, totalFee=90000) ===
REQUEST: POST /api/stays/2/complete
BODY: {"loyaltyCode":"PAW10"}
STATUS: 200
RESPONSE: {"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-29","nights":3,"totalPrice":600000,"status":"COMPLETED","rescheduleCount":1,"totalFee":90000,"loyaltyCode":"PAW10","discount":60000,"finalAmount":630000}

=== 3.2 Reject PAW10 on 1-night stay #6 (400) ===
REQUEST: POST /api/stays/6/complete
BODY: {"loyaltyCode":"PAW10"}
STATUS: 400
RESPONSE: {"error":"PAW10 requires a stay of at least 2 nights"}

=== 3.3 Reject invalid loyaltyCode on #6 (400) ===
REQUEST: POST /api/stays/6/complete
BODY: {"loyaltyCode":"INVALID"}
STATUS: 400
RESPONSE: {"error":"Invalid loyaltyCode: INVALID"}

=== 3.4 Reject cancel after COMPLETED (#2) ===
REQUEST: POST /api/stays/2/cancel
STATUS: 409
RESPONSE: {"error":"Only BOOKED stays can be cancelled"}

=== 3.5 Reject reschedule after COMPLETED (#2) ===
REQUEST: POST /api/stays/2/reschedule
BODY: {"newDate":"2026-12-30"}
STATUS: 409
RESPONSE: {"error":"Only BOOKED stays can be rescheduled"}

=== 3.6 Daily report 2026-12-29 ===
REQUEST: GET /api/reports/daily?date=2026-12-29
STATUS: 200
RESPONSE: {"date":"2026-12-29","smallCapacity":{"used":1,"remaining":3,"limit":4},"largeCapacity":{"used":0,"remaining":4,"limit":4},"completedCount":1,"totalPrice":600000,"totalFee":90000,"totalDiscount":60000,"totalFinalAmount":630000}

=== 3.7 Daily report 2026-12-26 ===
REQUEST: GET /api/reports/daily?date=2026-12-26
STATUS: 200
RESPONSE: {"date":"2026-12-26","smallCapacity":{"used":4,"remaining":0,"limit":4},"largeCapacity":{"used":1,"remaining":3,"limit":4},"completedCount":0,"totalPrice":0,"totalFee":0,"totalDiscount":0,"totalFinalAmount":0}

=== 3.8 Reject report missing date (400) ===
REQUEST: GET /api/reports/daily
STATUS: 400
RESPONSE: {"error":"date is required (YYYY-MM-DD)"}

=== 3.9 Reject report invalid calendar date (400) ===
REQUEST: GET /api/reports/daily?date=2026-02-31
STATUS: 400
RESPONSE: {"error":"date must be a valid calendar date in YYYY-MM-DD format"}
```

---

## 5. Phản biện mã agent – Vấn đề 4 (`sample-agent.diff`)

| STT | Vị trí / Đoạn mã lỗi | Hậu quả khi chạy thực tế | Cách sửa đúng |
|---|---|---|---|
| 1 | `StayService.java` – phương thức `cancelStay(Long stayId)` (dòng 9–11 trong `sample-agent.diff`, xóa đoạn kiểm tra `if (stay.getStatus() != StayStatus.BOOKED)`) | Đơn đã `CANCELLED` (như #4 Kiki) hoặc đã thanh toán `COMPLETED` (như #5 Max) vẫn bị huỷ lại thành `CANCELLED` thay vì bị chặn `409 Conflict`, làm sai lệch trạng thái chốt thanh toán và mất dữ liệu doanh thu trong báo cáo ngày. | Khôi phục kiểm tra `if (stay.getStatus() != StayStatus.BOOKED) { throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled"); }` trước khi cập nhật trạng thái. |
| 2 | `StayService.java` – phương thức `rescheduleStay` (dòng 27 trong `sample-agent.diff`: `long usedCapacity = stayRepository.countByCheckInDateAndStatus(newDate, StayStatus.BOOKED);`) | Đếm gộp chung cả chuồng `SMALL` và `LARGE` vào cùng một giới hạn 4 chỗ. Ngày `2026-12-26` đã đầy 4/4 chuồng `SMALL` nên khi khách đổi đơn `LARGE` (như #3 Lucky) sang `2026-12-26` sẽ bị từ chối nhầm `409 Conflict` dù chuồng `LARGE` vẫn còn trống 4/4 chỗ. | Lọc sức chứa tách riêng theo loại chuồng của đơn: `stayRepository.countByCheckInDateAndKennelTypeAndStatus(newDate, stay.getKennelType(), StayStatus.BOOKED)`. |
| 3 | `StayService.java` – phương thức `rescheduleStay` (dòng 32–35: `long daysBefore = ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate);` và dòng 41: `return new RescheduleResponse(stay, fee, List.of());`) | Tính `daysBefore` sai mốc (đo từ ngày cũ đến ngày mới thay vì từ `TODAY` đến ngày nhận chuồng cũ), khiến tính sai phí đổi lịch (0%/15%/30%); không chặn đơn quá hạn (`daysBefore < 0` -> `409`) hay `newDate` trùng ngày cũ/quá khứ (`400`); đồng thời trả về `List.of()` rỗng và không lưu lịch sử đổi xuống bảng `reschedule_logs` trong MySQL. | Tính `long daysBefore = ChronoUnit.DAYS.between(today, stay.getCheckInDate());`; chặn `newDate.equals(oldDate)` và `newDate.isBefore(today)` với `400`, chặn `daysBefore < 0` với `409`; lưu bản ghi `RescheduleLog` vào MySQL và truy vấn lại danh sách `history` theo `stayId` để trả về. |

---

## 6. Rà soát thay đổi, Build React & Lịch sử Git
Dán kết quả `git log --oneline`, `git diff --stat` (hoặc `git log --stat -n 3`), `git status` và kết quả `npm run build` ở `frontend/`:

```text
> git log --oneline
3de3d2e fix: use standard HQL LIKE escape, ignore backend/bin, and avoid favicon 404
7cb349f feat(frontend): connect React UI to PawCare stay, reschedule, complete, and report APIs
0fc8dcb feat(backend): implement PawCare database schema, REST APIs, and unit tests
6b151ec docs: add agent conventions, specification, and implementation plan
2024034 chore: initial starter-kit baseline

> git diff --stat 2024034..HEAD
 AGENTS.md                                          |  39 +++
 docs/IMPLEMENTATION_PLAN.md                        |  31 ++
 docs/SPECIFICATION.md                              | 130 +++++++
 pawcare-clinic/.gitignore                          |   2 +
 .../com/pawcare/controller/ReportController.java   |  24 ++
 .../com/pawcare/controller/StayController.java     |  64 ++++
 .../java/com/pawcare/dto/CompleteStayRequest.java  |   3 +
 .../java/com/pawcare/dto/CreateStayRequest.java    |   8 +
 .../java/com/pawcare/dto/DailyReportResponse.java  |  13 +
 .../main/java/com/pawcare/dto/ErrorResponse.java   |   3 +
 .../com/pawcare/dto/KennelCapacitySummary.java     |   3 +
 .../com/pawcare/dto/RescheduleLogResponse.java     |  25 ++
 .../java/com/pawcare/dto/RescheduleResponse.java   |   8 +
 .../com/pawcare/dto/RescheduleStayRequest.java     |   3 +
 .../main/java/com/pawcare/dto/StayResponse.java    |  39 +++
 .../main/java/com/pawcare/entity/KennelType.java   |  31 ++
 .../java/com/pawcare/entity/RescheduleLog.java     |  85 +++++
 .../src/main/java/com/pawcare/entity/Stay.java     | 166 +++++++++
 .../main/java/com/pawcare/entity/StayStatus.java   |  22 ++
 .../java/com/pawcare/exception/ApiException.java   |  17 +
 .../pawcare/exception/GlobalExceptionHandler.java  |  37 ++
 .../repository/RescheduleLogRepository.java        |   9 +
 .../com/pawcare/repository/StayRepository.java     |  25 ++
 .../java/com/pawcare/service/DateValidation.java   |  28 ++
 .../java/com/pawcare/service/ReportService.java    |  71 ++++
 .../main/java/com/pawcare/service/StayService.java | 243 +++++++++++++
 .../java/com/pawcare/service/TodayProvider.java    |  19 +
 .../src/main/resources/application.properties      |   1 +
 .../pawcare/service/StayAndReportServiceTest.java  | 284 +++++++++++++++
 pawcare-clinic/database/init.sql                   |  20 +-
 pawcare-clinic/frontend/index.html                 |   1 +
 pawcare-clinic/frontend/src/App.jsx                | 381 +++++++++++++++++++--
 pawcare-clinic/frontend/src/api.js                 |  79 +++++
 pawcare-clinic/frontend/src/styles.css             |  59 +++-
 34 files changed, 1940 insertions(+), 33 deletions(-)

(Rà soát diff: Không sửa sample-agent.diff, không theo dõi .env, backend/build/, backend/.gradle/, backend/bin/, frontend/node_modules/, frontend/dist/.)

> git status
On branch main
nothing to commit, working tree clean

> npm run build (in pawcare-clinic/frontend/)
vite v5.4.21 building for production...
transforming...
✓ 32 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.46 kB │ gzip:  0.30 kB
dist/assets/index-BC0p668L.css    1.77 kB │ gzip:  0.72 kB
dist/assets/index-D6sUquW5.js   152.71 kB │ gzip: 48.81 kB
✓ built in 406ms
```
