# Đặc tả hệ thống PawCare Clinic (`docs/spec.md`)

Mốc ngày hệ thống mặc định: `TODAY = 2026-12-20` (`PAWCARE_TODAY`).
Dữ liệu nền: 9 đơn mẫu (`#1`–`#9`) trong `pawcare-clinic/database/init.sql`.

## 1. User Stories
- **Vấn đề 1 (Quản lý đơn cốt lõi):** Là lễ tân PawCare, mình muốn xem/lọc danh sách đơn theo tên thú cưng và trạng thái, tạo đơn lưu trú mới có kiểm tra sức chứa và huỷ đơn mà không xoá dữ liệu, để quản lý lịch gửi thú cưng chính xác.
- **Vấn đề 2 (Đổi lịch & Lịch sử):** Là lễ tân PawCare, mình muốn đổi ngày nhận chuồng cho đơn đang `BOOKED` với mức phí tự động theo số ngày báo trước và lưu lịch sử đổi lịch, để khách hàng đổi kế hoạch minh bạch mà không mất dấu vết.
- **Vấn đề 3 (Hoàn tất đơn & Báo cáo ngày):** Là lễ tân và quản lý PawCare, mình muốn chốt thanh toán đơn (có áp mã ưu đãi `PAW10`) và xem báo cáo công suất chuồng cùng doanh thu theo ngày, để quyết toán chính xác và theo dõi tình trạng chuồng.

## 2. Thiết kế dữ liệu MySQL
- Bảng `stays` (mở rộng cột từ `init.sql` qua Hibernate `ddl-auto=update` và giữ tương thích 9 dòng mẫu):
  - Có sẵn: `id`, `pet_name`, `owner_name`, `kennel_type` (`SMALL`/`LARGE`), `check_in_date`, `nights`, `total_price`, `status` (`BOOKED`/`CANCELLED`/`COMPLETED`).
  - Bổ sung (giá trị mặc định `0` cho dữ liệu sẵn có): `reschedule_count INT NOT NULL DEFAULT 0`, `total_fee INT NOT NULL DEFAULT 0`, `discount INT NOT NULL DEFAULT 0`, `final_amount INT NOT NULL DEFAULT 0`, `loyalty_code VARCHAR(50) NULL`.
- Bảng `reschedule_logs` (lưu bền vững lịch sử từng lần đổi):
  - `id BIGINT AUTO_INCREMENT PRIMARY KEY`
  - `stay_id BIGINT NOT NULL` (FK → `stays.id`)
  - `old_check_in_date DATE NOT NULL`
  - `new_check_in_date DATE NOT NULL`
  - `lead_days INT NOT NULL`
  - `fee INT NOT NULL`
  - `changed_at DATE NOT NULL` (lưu `TODAY`)

## 3. Hợp đồng API & Tiêu chí chấp nhận

### Vấn đề 1 — Quản lý đơn lưu trú cốt lõi
1. **Xem & lọc danh sách:** `GET /api/stays?petName=&status=`
   - Trả về mảng đơn sắp xếp tăng dần theo `id` (HTTP `200`).
   - `petName`: cắt khoảng trắng thừa hai đầu (`trim`), tìm gần đúng không phân biệt hoa/thường (`" milo "` → trả về đơn `#1 Milo`).
   - `status`: nếu có giá trị phải thuộc `BOOKED`, `CANCELLED`, `COMPLETED`; giá trị khác (VD `PENDING`) → HTTP `400` `{ "error": "..." }`.
2. **Tạo đơn mới:** `POST /api/stays`
   - Body: `{ petName, ownerName, kennelType, checkInDate, nights }`.
   - Validate: `petName`/`ownerName` không rỗng; `kennelType` thuộc `SMALL` (200.000/đêm) hoặc `LARGE` (250.000/đêm); `checkInDate` đúng `YYYY-MM-DD`, là ngày lịch hợp lệ (`2026-02-31` → `400`), `>= TODAY` (`2026-12-19` → `400`); `nights` số nguyên `1..30` (`0` hoặc `31` → `400`).
   - Kiểm sức chứa: đếm đơn `BOOKED` cùng `kennelType` và `checkInDate`; nếu đã `>= 4` (VD `SMALL` ngày `2026-12-26` đã có 4 đơn `#6`–`#9`) → HTTP `409`; `LARGE` ngày `2026-12-26` vẫn còn 4 chỗ → cho phép tạo (`201`).
   - Tính `totalPrice = pricePerNight * nights`, lưu `status = BOOKED`, trả HTTP `201`.
3. **Huỷ đơn:** `POST /api/stays/{id}/cancel`
   - Chỉ huỷ đơn `BOOKED` → đổi `status = CANCELLED` (không xoá dòng trong MySQL), trả HTTP `200`.
   - Đơn đã `CANCELLED` (VD `#4`) hoặc `COMPLETED` (VD `#5`) → HTTP `409`.
   - Đơn không tồn tại (VD `#999`) → HTTP `404`.

### Vấn đề 2 — Đổi ngày nhận chuồng & Lịch sử đổi lịch
4. **Đổi ngày nhận chuồng:** `POST /api/stays/{id}/reschedule` (body `{ newCheckInDate }`)
   - Đơn không tồn tại → `404`; đơn không phải `BOOKED` → `409`.
   - `newCheckInDate` sai định dạng / ngày lịch không tồn tại / `< TODAY` / trùng `checkInDate` hiện tại → `400`.
   - Số lần đổi `rescheduleCount >= 2` → `409` (chặn lần thứ 3).
   - Ngày cũ đã qua (`leadDays = ChronoUnit.DAYS.between(TODAY, oldCheckInDate) < 0`) → `409`.
   - Ngày mới đã đủ 4 đơn `BOOKED` cùng `kennelType` (VD chuyển `SMALL` sang `2026-12-26`) → `409`; nhưng chuyển `LARGE` (VD `#3 Lucky`) sang `2026-12-26` vẫn hợp lệ (`200`).
   - Công thức phí đổi theo `leadDays`:
     - `leadDays >= 3`: `fee = 0` (VD `#1 Milo`, cũ `2026-12-25`, báo trước 5 ngày → `0 VND`).
     - `leadDays` là `1` hoặc `2`: `fee = Math.round(totalPrice * 0.15)` (VD `#2 Bong`, cũ `2026-12-22`, báo trước 2 ngày, `600000 * 0.15 = 90000 VND`).
     - `leadDays == 0`: `fee = Math.round(totalPrice * 0.30)` (VD `#3 Lucky`, cũ `2026-12-20`, báo trước 0 ngày, `500000 * 0.30 = 150000 VND`).
   - Cập nhật `checkInDate`, `rescheduleCount += 1`, `totalFee += fee`, ghi 1 dòng vào `reschedule_logs`, trả HTTP `200` gồm `{ stay, fee, history }`.
5. **Xem lịch sử đổi lịch:** `GET /api/stays/{id}/reschedules`
   - Đơn không tồn tại → `404`; trả danh sách lịch sử đổi của đơn (HTTP `200`).

### Vấn đề 3 — Hoàn tất đơn (mã `PAW10`) & Báo cáo ngày
6. **Hoàn tất đơn:** `POST /api/stays/{id}/complete` (body `{ loyaltyCode }` tuỳ chọn)
   - Đơn không tồn tại → `404`; đơn không phải `BOOKED` → `409`.
   - `loyaltyCode` rỗng/null → `discount = 0`.
   - `loyaltyCode` là `"PAW10"` (trim) và `nights >= 2` → `discount = Math.min(100000, Math.round(totalPrice * 0.10))` (VD `#2 Bong`: `600000 * 10% = 60000`, `finalAmount = 600000 + totalFee - 60000`).
   - `loyaltyCode` khác `"PAW10"` hoặc dùng `"PAW10"` cho đơn `< 2` đêm (VD `#6 Su`, 1 đêm) → HTTP `400`.
   - `finalAmount = totalPrice + totalFee - discount`, chuyển `status = COMPLETED`, lưu bền vững `discount`, `finalAmount`, `loyaltyCode`, trả HTTP `200`.
   - Sau `COMPLETED`, mọi yêu cầu đổi lịch hoặc huỷ đều trả `409`.
7. **Báo cáo công suất và doanh thu theo ngày:** `GET /api/reports/daily?date=YYYY-MM-DD`
   - Thiếu `date` hoặc sai định dạng/ngày lịch không hợp lệ → HTTP `400`.
   - Trả HTTP `200` gồm:
     - `date`
     - `capacity`: tách riêng `SMALL` và `LARGE` (`used`, `available = 4 - used`, `limit = 4`, đếm trên các đơn `BOOKED` có `checkInDate == date`).
     - `revenue`: thống kê trên các đơn `COMPLETED` có `checkInDate == date` gồm `completedCount`, `baseRevenue` (tổng `totalPrice`), `totalRescheduleFee` (tổng `totalFee`), `totalDiscount` (tổng `discount`), `netRevenue` (tổng `finalAmount`).

## 4. Ngoài phạm vi
- Đăng nhập, phân quyền người dùng (JWT/Session).
- Thanh toán trực tuyến, xuất hoá đơn PDF, gửi email/SMS.
- Sửa thông tin thú cưng/chủ nuôi/số đêm sau khi đã tạo đơn.
- Quản lý nhiều chi nhánh hoặc tự thay đổi sức chứa khác 4 chỗ/ngày/loại.
- Sửa đổi tệp `sample-agent.diff` hoặc đọc/sửa tệp `.env`.
