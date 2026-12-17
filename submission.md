# PHIẾU NỘP BÀI – HACKATHON 01 (150 PHÚT)

- **Mã đề:** 01
- **Họ và tên:** Trần Đăng Việt
- **Lớp:** CNTT1
- **Link repository GitHub:** https://github.com/Viet2k6/CNTT1_AIDD_Hackathon01
- **Hệ điều hành:** Windows 11
- **Phiên bản Java, Gradle, Node:** Java 17.0.12 (Gradle Daemon) / Java 23.0.2, Gradle 9.8.0 (`gradlew.bat`), Node v22.18.0, npm 11.6.0, MySQL 8.0

---

## 1. Tóm tắt quy trình AI-Driven & Tài liệu trong repository
Liệt kê đường dẫn các tệp quy ước, phân tích/đặc tả và kế hoạch bạn đã tạo trong repository:

```text
- Quy ước dự án (Project Conventions): AGENTS.md
  + Quy định lệnh chạy/kiểm tra, cấu trúc thư mục, chuẩn đặt tên tiếng Anh, parse ngày nghiêm ngặt (ResolverStyle.STRICT), mốc TODAY mặc định 2026-12-20, mã lỗi 400/404/409, làm tròn Math.round, và các điều cấm (không mở/commit .env, không sửa sample-agent.diff, không xoá cứng dòng stays).
- Đặc tả yêu cầu & trường hợp biên (Specification): docs/spec.md
  + User stories, thiết kế mở rộng bảng MySQL (stays + reschedule_logs), hợp đồng API kèm tiêu chí chấp nhận cụ thể cho Vấn đề 1–3, toàn bộ ca lỗi biên và mục Ngoài phạm vi.
- Kế hoạch triển khai theo bước (Implementation Plan): docs/plan.md
  + Chia nhỏ thành 5 Task theo thứ tự phụ thuộc (Entity/Repo/Exception -> Vấn đề 1 -> Vấn đề 2 -> Vấn đề 3 & Build React -> Phản biện diff & submission.md), mỗi Task có lệnh Run và kết quả Expected kiểm chứng được.
- Quy trình Git: Commit gốc (05b9d3d) trước khi chỉnh sửa -> Commit riêng tài liệu (b72660a) -> Commit từng Vấn đề sau khi chạy kiểm chứng thật trên MySQL (595ee75, 5f5a2fe, 5986c4d) -> Commit hoàn thiện submission.md.
```

---

## 2. Bằng chứng chạy thật – Vấn đề 1 (Quản lý đơn cốt lõi: Danh sách, Lọc, Tạo đơn, Huỷ đơn)
Dán đầu vào và kết quả chạy thực tế (cả ca thành công lẫn ca lỗi biên như tìm `" milo "`, trạng thái sai, đầy 4 chuồng, huỷ đơn đã huỷ):

```text
Môi trường chạy: PAWCARE_TODAY="2026-12-20", MySQL pawcare_db nạp sạch từ pawcare-clinic/database/init.sql (9 đơn #1-#9).

1) Health check:
GET http://localhost:8080/api/health -> HTTP 200
{"ok":true,"today":"2026-12-20"}

2) Xem danh sách toàn bộ đơn (tăng dần theo id):
GET http://localhost:8080/api/stays -> HTTP 200
Trả về đủ 9 đơn từ id=1 (Milo) đến id=9 (Xoai), sắp xếp tăng dần theo id.

3) Lọc theo tên thú cưng (trim khoảng trắng + không phân biệt hoa/thường):
GET http://localhost:8080/api/stays?petName=%20milo%20 -> HTTP 200
[{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-25","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":0,"loyaltyCode":null}]

4) Lọc trạng thái không hợp lệ -> 400:
GET http://localhost:8080/api/stays?status=PENDING -> HTTP 400
{"error":"Invalid status: PENDING. Allowed values: BOOKED, CANCELLED, COMPLETED"}

5) Tạo đơn mới hợp lệ (SMALL, 2 đêm = 400.000 VND) -> 201:
POST http://localhost:8080/api/stays
Body: {"petName":"Corgi","ownerName":"Tran Dang Viet","kennelType":"SMALL","checkInDate":"2026-12-24","nights":2}
-> HTTP 201
{"id":10,"petName":"Corgi","ownerName":"Tran Dang Viet","kennelType":"SMALL","checkInDate":"2026-12-24","nights":2,"totalPrice":400000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":0,"loyaltyCode":null}

6) Tạo đơn ngày lịch không tồn tại (2026-02-31) -> 400:
POST http://localhost:8080/api/stays
Body: {"petName":"BadDate","ownerName":"Test","kennelType":"SMALL","checkInDate":"2026-02-31","nights":1}
-> HTTP 400
{"error":"Invalid calendar date for checkInDate: 2026-02-31 (expected YYYY-MM-DD)"}

7) Tạo đơn ngày trước TODAY (2026-12-19 < 2026-12-20) -> 400:
POST http://localhost:8080/api/stays
Body: {"petName":"PastDate","ownerName":"Test","kennelType":"SMALL","checkInDate":"2026-12-19","nights":1}
-> HTTP 400
{"error":"checkInDate (2026-12-19) cannot be before TODAY (2026-12-20)"}

8) Kiểm sức chứa đầy 4 đơn BOOKED cho SMALL ngày 2026-12-26 -> 409 (và LARGE cùng ngày vẫn tạo được -> 201):
POST http://localhost:8080/api/stays
Body: {"petName":"FullSmall","ownerName":"Test","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1}
-> HTTP 409
{"error":"Capacity full for SMALL on 2026-12-26 (maximum 4 BOOKED stays)"}

POST http://localhost:8080/api/stays
Body: {"petName":"OkLarge","ownerName":"Test","kennelType":"LARGE","checkInDate":"2026-12-26","nights":2}
-> HTTP 201
{"id":11,"petName":"OkLarge","ownerName":"Test","kennelType":"LARGE","checkInDate":"2026-12-26","nights":2,"totalPrice":500000,"status":"BOOKED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":0,"loyaltyCode":null}

9) Huỷ đơn đã CANCELLED (#4) -> 409; không tồn tại (#999) -> 404; huỷ đơn BOOKED (#1) -> 200 và còn dòng trong MySQL:
POST http://localhost:8080/api/stays/4/cancel -> HTTP 409
{"error":"Only BOOKED stays can be cancelled (current status: CANCELLED)"}

POST http://localhost:8080/api/stays/999/cancel -> HTTP 404
{"error":"Stay not found with id: 999"}

POST http://localhost:8080/api/stays/1/cancel -> HTTP 200
{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-25","nights":2,"totalPrice":400000,"status":"CANCELLED","rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":0,"loyaltyCode":null}

Kiểm tra trực tiếp MySQL (SELECT id, pet_name, status FROM pawcare_db.stays WHERE id = 1;):
id  pet_name  status
1   Milo      CANCELLED
```

---

## 3. Bằng chứng chạy thật – Vấn đề 2 (Đổi ngày nhận chuồng & Lịch sử đổi lịch)
Dán đầu vào và kết quả chạy thực tế (phí 0%, phí 15%, phí 30%, chặn lần 3, chặn đầy 4 chỗ cùng loại, lịch sử đổi):

```text
Môi trường chạy: PAWCARE_TODAY="2026-12-20", MySQL nạp sạch từ init.sql.

1) Phí 0% (>= 3 ngày báo trước) — Đơn #1 Milo (cũ 2026-12-25, báo trước 5 ngày) đổi 2 lần liên tiếp:
POST http://localhost:8080/api/stays/1/reschedule {"newCheckInDate":"2026-12-28"} -> HTTP 200
{"stay":{"id":1,"petName":"Milo","checkInDate":"2026-12-28","totalPrice":400000,"status":"BOOKED","rescheduleCount":1,"totalFee":0},"fee":0,"history":[{"id":1,"stayId":1,"oldCheckInDate":"2026-12-25","newCheckInDate":"2026-12-28","leadDays":5,"fee":0,"changedAt":"2026-12-20"}]}

POST http://localhost:8080/api/stays/1/reschedule {"newCheckInDate":"2026-12-29"} -> HTTP 200
{"stay":{"id":1,"petName":"Milo","checkInDate":"2026-12-29","totalPrice":400000,"status":"BOOKED","rescheduleCount":2,"totalFee":0},"fee":0,"history":[{"id":1,...,"leadDays":5,"fee":0},{"id":2,"stayId":1,"oldCheckInDate":"2026-12-28","newCheckInDate":"2026-12-29","leadDays":8,"fee":0,"changedAt":"2026-12-20"}]}

2) Chặn lần đổi thứ 3 -> 409:
POST http://localhost:8080/api/stays/1/reschedule {"newCheckInDate":"2026-12-30"} -> HTTP 409
{"error":"Reschedule limit reached (maximum 2 reschedules per stay)"}

3) Phí 15% (1–2 ngày báo trước) — Đơn #2 Bong (SMALL, cũ 2026-12-22, báo trước 2 ngày, 600.000 * 15% = 90.000):
POST http://localhost:8080/api/stays/2/reschedule {"newCheckInDate":"2026-12-29"} -> HTTP 200
{"stay":{"id":2,"petName":"Bong","checkInDate":"2026-12-29","totalPrice":600000,"status":"BOOKED","rescheduleCount":1,"totalFee":90000},"fee":90000,"history":[{"id":3,"stayId":2,"oldCheckInDate":"2026-12-22","newCheckInDate":"2026-12-29","leadDays":2,"fee":90000,"changedAt":"2026-12-20"}]}

4) Chặn đầy 4 chỗ cùng loại SMALL ngày 2026-12-26 -> 409:
POST http://localhost:8080/api/stays/2/reschedule {"newCheckInDate":"2026-12-26"} -> HTTP 409
{"error":"Capacity full for SMALL on 2026-12-26 (maximum 4 BOOKED stays)"}

5) Phí 30% (0 ngày, trong ngày nhận chuồng) & tách riêng sức chứa LARGE — Đơn #3 Lucky (LARGE, cũ 2026-12-20, 500.000 * 30% = 150.000) sang 2026-12-26:
POST http://localhost:8080/api/stays/3/reschedule {"newCheckInDate":"2026-12-26"} -> HTTP 200
{"stay":{"id":3,"petName":"Lucky","kennelType":"LARGE","checkInDate":"2026-12-26","totalPrice":500000,"status":"BOOKED","rescheduleCount":1,"totalFee":150000},"fee":150000,"history":[{"id":4,"stayId":3,"oldCheckInDate":"2026-12-20","newCheckInDate":"2026-12-26","leadDays":0,"fee":150000,"changedAt":"2026-12-20"}]}

6) Các ca lỗi trạng thái & ngày mới:
POST /api/stays/4/reschedule (CANCELLED) -> HTTP 409 {"error":"Only BOOKED stays can be rescheduled (current status: CANCELLED)"}
POST /api/stays/5/reschedule (COMPLETED) -> HTTP 409 {"error":"Only BOOKED stays can be rescheduled (current status: COMPLETED)"}
POST /api/stays/999/reschedule           -> HTTP 404 {"error":"Stay not found with id: 999"}
POST /api/stays/6/reschedule {"newCheckInDate":"2026-02-31"} -> HTTP 400 {"error":"Invalid calendar date for newCheckInDate: 2026-02-31 (expected YYYY-MM-DD)"}
POST /api/stays/6/reschedule {"newCheckInDate":"2026-12-19"} -> HTTP 400 {"error":"newCheckInDate (2026-12-19) cannot be before TODAY (2026-12-20)"}
POST /api/stays/6/reschedule {"newCheckInDate":"2026-12-26"} -> HTTP 400 {"error":"newCheckInDate must be different from current checkInDate (2026-12-26)"}

7) Xem lịch sử đổi lịch (API & MySQL reschedule_logs):
GET http://localhost:8080/api/stays/1/reschedules -> HTTP 200
[{"id":1,"stayId":1,"oldCheckInDate":"2026-12-25","newCheckInDate":"2026-12-28","leadDays":5,"fee":0,"changedAt":"2026-12-20"},{"id":2,"stayId":1,"oldCheckInDate":"2026-12-28","newCheckInDate":"2026-12-29","leadDays":8,"fee":0,"changedAt":"2026-12-20"}]

MySQL SELECT id, stay_id, old_check_in_date, new_check_in_date, lead_days, fee, changed_at FROM pawcare_db.reschedule_logs ORDER BY id;
id  stay_id  old_check_in_date  new_check_in_date  lead_days  fee     changed_at
1   1        2026-12-25         2026-12-28         5          0       2026-12-20
2   1        2026-12-28         2026-12-29         8          0       2026-12-20
3   2        2026-12-22         2026-12-29         2          90000   2026-12-20
4   3        2026-12-20         2026-12-26         0          150000  2026-12-20
```

---

## 4. Bằng chứng chạy thật – Vấn đề 3 (Hoàn tất đơn với PAW10 & Báo cáo theo ngày)
Dán đầu vào và kết quả chạy thực tế (hoàn tất đơn #2 có PAW10, từ chối mã sai/đơn 1 đêm, báo cáo ngày 2026-12-29 & 2026-12-26):

```text
Môi trường chạy: PAWCARE_TODAY="2026-12-20", MySQL nạp sạch từ init.sql.

1) Đổi lịch #2 Bong sang 2026-12-29 (fee=90.000), rồi hoàn tất với PAW10 (10% của 600.000 = 60.000, finalAmount = 600.000 + 90.000 - 60.000 = 630.000):
POST http://localhost:8080/api/stays/2/complete {"loyaltyCode":"PAW10"} -> HTTP 200
{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-29","nights":3,"totalPrice":600000,"status":"COMPLETED","rescheduleCount":1,"totalFee":90000,"discount":60000,"finalAmount":630000,"loyaltyCode":"PAW10"}

2) Sau khi COMPLETED, không cho phép huỷ hoặc đổi lịch -> 409:
POST http://localhost:8080/api/stays/2/cancel -> HTTP 409
{"error":"Only BOOKED stays can be cancelled (current status: COMPLETED)"}
POST http://localhost:8080/api/stays/2/reschedule {"newCheckInDate":"2026-12-30"} -> HTTP 409
{"error":"Only BOOKED stays can be rescheduled (current status: COMPLETED)"}

3) Kiểm trần giảm giá 100.000 VND của PAW10 (tạo đơn #10 Husky LARGE 6 đêm = 1.500.000, 10% = 150.000 -> giảm tối đa 100.000):
POST http://localhost:8080/api/stays/10/complete {"loyaltyCode":"PAW10"} -> HTTP 200
{"id":10,"petName":"Husky","ownerName":"Cap Test","kennelType":"LARGE","checkInDate":"2026-12-29","nights":6,"totalPrice":1500000,"status":"COMPLETED","rescheduleCount":0,"totalFee":0,"discount":100000,"finalAmount":1400000,"loyaltyCode":"PAW10"}

4) Từ chối mã ưu đãi sai, đơn 1 đêm dùng PAW10, trạng thái sai và không tồn tại:
POST http://localhost:8080/api/stays/1/complete {"loyaltyCode":"SALE50"} -> HTTP 400
{"error":"Invalid loyaltyCode: SALE50 (only PAW10 is supported)"}
POST http://localhost:8080/api/stays/6/complete {"loyaltyCode":"PAW10"}  -> HTTP 400
{"error":"Loyalty code PAW10 requires at least 2 nights (current nights: 1)"}
POST http://localhost:8080/api/stays/4/complete {} -> HTTP 409
{"error":"Only BOOKED stays can be completed (current status: CANCELLED)"}
POST http://localhost:8080/api/stays/999/complete {} -> HTTP 404
{"error":"Stay not found with id: 999"}

5) Báo cáo công suất và doanh thu theo ngày (2026-12-29, 2026-12-26 và lỗi ngày sai/thiếu):
GET http://localhost:8080/api/reports/daily?date=2026-12-29 -> HTTP 200
{"date":"2026-12-29","capacity":{"small":{"used":0,"available":4,"limit":4},"large":{"used":0,"available":4,"limit":4}},"revenue":{"completedCount":2,"baseRevenue":2100000,"totalRescheduleFee":90000,"totalDiscount":160000,"netRevenue":2030000}}

GET http://localhost:8080/api/reports/daily?date=2026-12-26 -> HTTP 200
{"date":"2026-12-26","capacity":{"small":{"used":4,"available":0,"limit":4},"large":{"used":0,"available":4,"limit":4}},"revenue":{"completedCount":0,"baseRevenue":0,"totalRescheduleFee":0,"totalDiscount":0,"netRevenue":0}}

GET http://localhost:8080/api/reports/daily?date=2026-02-31 -> HTTP 400
{"error":"Invalid calendar date for date: 2026-02-31 (expected YYYY-MM-DD)"}

GET http://localhost:8080/api/reports/daily -> HTTP 400
{"error":"date is required (YYYY-MM-DD)"}
```

---

## 5. Phản biện mã agent – Vấn đề 4 (`sample-agent.diff`)

| STT | Vị trí / Đoạn mã lỗi | Hậu quả khi chạy thực tế | Cách sửa đúng |
|---|---|---|---|
| 1 | `StayService.java` — hàm `cancelStay` (`sample-agent.diff` dòng 9–11): agent xoá bỏ khối kiểm tra `- if (stay.getStatus() != StayStatus.BOOKED) { throw new ApiException(HttpStatus.CONFLICT, ...); }`. | Cho phép huỷ lại cả các đơn đã `COMPLETED` (như `#5 Max`) hoặc đã `CANCELLED` (`#4 Kiki`) với mã `200` thay vì chặn `409 Conflict`. Khi đơn đã chốt thanh toán bị đổi ngược sang `CANCELLED`, báo cáo doanh thu bị hụt và vòng đời trạng thái bị phá vỡ. | Giữ lại kiểm tra `if (stay.getStatus() != StayStatus.BOOKED)` trước khi gán `StayStatus.CANCELLED`, ném `ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled")`. |
| 2 | `StayService.java` — hàm `rescheduleStay` (`sample-agent.diff` dòng 27–30): `stayRepository.countByCheckInDateAndStatus(newDate, StayStatus.BOOKED)` không lọc theo `kennelType`. | Gộp chung sức chứa của chuồng `SMALL` và `LARGE` vào cùng ngưỡng 4 chỗ/ngày thay vì 4 chỗ riêng mỗi loại. Ví dụ ngày `2026-12-26` đã đủ 4 đơn `SMALL` (`#6`–`#9`) nhưng 0 đơn `LARGE`, việc đổi đơn `#3 Lucky` (`LARGE`) sang ngày này sẽ bị từ chối oan `409` dù chuồng `LARGE` còn trống cả 4 chỗ. | Thay bằng truy vấn đếm theo đúng loại chuồng của đơn đang đổi: `stayRepository.countByKennelTypeAndCheckInDateAndStatus(stay.getKennelType(), newDate, StayStatus.BOOKED)` rồi so với `MAX_CAPACITY_PER_TYPE` (4). |
| 3 | `StayService.java` — hàm `rescheduleStay` (`sample-agent.diff` dòng 32–35 & 41): `long daysBefore = ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate);` (tính khoảng cách giữa ngày cũ và ngày mới thay vì `TODAY -> ngày cũ`), đồng thời thiếu kiểm tra `newDate < TODAY`, `newDate == oldDate`, `leadDays < 0` và trả lịch sử rỗng `List.of()` không lưu DB. | Tính sai hoàn toàn biểu phí đổi lịch: đơn đổi ngay trong ngày nhận chuồng (`#3 Lucky`, `2026-12-20` trùng `TODAY`, đáng lẽ phí 30% = `150.000 VND`) dời sang `2026-12-26` sẽ có `daysBefore = 6` và bị tính miễn phí `0 VND`; ngược lại đơn báo trước >= 3 ngày nhưng dời 1 ngày lại bị thu oan 15%. Ngoài ra cho phép dời về ngày quá khứ/trùng ngày cũ và mất toàn bộ lịch sử đổi lịch sau khi tải lại trang. | Validate `newDate` không trước `TODAY` và khác `stay.getCheckInDate()` (trả `400`); tính `long leadDays = ChronoUnit.DAYS.between(today, oldCheckInDate)`; nếu `leadDays < 0` trả `409`; tính phí theo `leadDays` (`>= 3`: 0, `1..2`: 15%, `0`: 30%); lưu bản ghi `RescheduleLog` vào MySQL và trả danh sách lịch sử thật thay vì `List.of()`. |

---

## 6. Rà soát thay đổi, Build React & Lịch sử Git
Dán kết quả `git log --oneline`, `git diff --stat` (hoặc `git log --stat -n 3`), `git status` và kết quả `npm run build` ở `frontend/`:

```text
=== git log --oneline (trước commit submission.md) ===
5986c4d feat(problem-3): implement stay completion with PAW10, daily report, and React UI
5f5a2fe feat(problem-2): implement stay rescheduling with fee rules and persistent history
595ee75 feat(problem-1): implement core stay CRUD, filtering, capacity check, and cancel
b72660a docs: add AGENTS.md, spec, and implementation plan
05b9d3d chore: initial starter kit baseline

=== git diff --stat 05b9d3d..HEAD ===
 AGENTS.md                                          |  44 ++
 docs/plan.md                                       | 102 +++++
 docs/spec.md                                       |  76 ++++
 .../main/java/com/pawcare/config/CorsConfig.java   |   2 +-
 .../com/pawcare/controller/ReportController.java   |  23 ++
 .../com/pawcare/controller/StayController.java     |  64 +++
 .../java/com/pawcare/dto/CompleteStayRequest.java  |  13 +
 .../java/com/pawcare/dto/CreateStayRequest.java    |  49 +++
 .../java/com/pawcare/dto/DailyReportResponse.java  | 110 +++++
 .../java/com/pawcare/dto/RescheduleRequest.java    |  13 +
 .../java/com/pawcare/dto/RescheduleResponse.java   |  29 ++
 .../java/com/pawcare/entity/RescheduleLog.java     |  91 +++++
 .../src/main/java/com/pawcare/entity/Stay.java     | 157 ++++++++
 .../java/com/pawcare/exception/ApiException.java   |  16 +
 .../pawcare/exception/GlobalExceptionHandler.java  |  29 ++
 .../repository/RescheduleLogRepository.java        |   9 +
 .../com/pawcare/repository/StayRepository.java     |  15 +
 .../java/com/pawcare/service/ReportService.java    |  62 +++
 .../main/java/com/pawcare/service/StayService.java | 326 +++++++++++++++
 pawcare-clinic/frontend/src/App.jsx                | 444 ++++++++++++++++++---
 pawcare-clinic/frontend/src/styles.css             |   7 +
 21 files changed, 1627 insertions(+), 54 deletions(-)
(Đã kiểm tra: sample-agent.diff và database/init.sql nguyên vẹn; .env, backend/build/, backend/.gradle/, frontend/node_modules/, frontend/dist/ không nằm trong Git.)

=== npm run build (pawcare-clinic/frontend) ===
> pawcare-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
transforming...
✓ 31 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-CdALpyH4.css    1.34 kB │ gzip:  0.57 kB
dist/assets/index-DKXM5SyS.js   153.05 kB │ gzip: 48.77 kB
✓ built in 1.40s
```
