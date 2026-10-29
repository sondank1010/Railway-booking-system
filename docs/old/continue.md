# Tiếp tục: Booking, Payment, Ticket, Auth và Redis

Cập nhật: 2026-10-06. Đây là tài liệu bàn giao ngữ cảnh cho chat mới.

## 1. Yêu cầu và cách hỗ trợ người dùng

- Người dùng đang tự xây dựng dự án railway + bus booking bằng Spring Boot, JPA/Hibernate, PostgreSQL, Maven; frontend riêng.
- Đọc `AGENTS.md` ở root và code thực tế trước khi hướng dẫn. Không giả định tài liệu API minh họa khớp entity/schema.
- Người dùng muốn hướng dẫn từng bước, code chuẩn và dễ đọc, giải thích theo codebase hiện tại. Không mặc định tự triển khai toàn bộ roadmap khi chỉ được yêu cầu hướng dẫn.
- Ưu tiên hoàn thành từng mốc nhỏ có kiểm chứng để tránh rối giữa booking, locking, payment, auth và Redis.
- PostgreSQL là nguồn sự thật cho giao dịch. Không thêm microservices, broker hoặc distributed lock khi chưa có nhu cầu.
- Redis là mong muốn của người dùng ở giai đoạn sau; waiting room không phải điều kiện để hoàn thành booking. AGENTS.md yêu cầu tránh biến dự án thành bản sao TicketRush.

## 2. Trạng thái đã kiểm tra trong code

Các đường dẫn dưới đây tương đối với repository root:

- Backend package: `project-backend/src/main/java/dev/sondank/projectbackend`.
- `controller/BookingController.java`: base path `/api/v1/bookings`; mới có `POST /create` gọi `BookingService.createBooking()`.
- `service/BookingService.java`: đã tạo booking `PENDING`, passengers và tickets `HELD` trong transaction; giữ ghế 15 phút, giới hạn bởi thời điểm khởi hành; gán `expiresAt` và `heldUntil`.
- Service kiểm tra chặng/ghế/giá, kiểm tra ticket xung đột rồi persist; bắt SQLSTATE `23P01` thành HTTP 409.
- `repository/TicketRepository.java`: query tìm chặng giao nhau dựa vào ghế, trip và trạng thái `HELD`/`CONFIRMED`; chưa loại ticket hết hạn theo thời gian.
- `db/snapshot2/db_snapshot2.1_forPostgres.sql`: có exclusion constraint `ex_ticket_no_overlapping_active_segments` trên `trip_seat_id` và `int4range(origin_sequence, destination_sequence, '[)')`, áp dụng cho `HELD`/`CONFIRMED`.
- Chưa kiểm tra database đang chạy có thực sự chứa constraint đó hay không. Snapshot không phải bằng chứng trạng thái database.
- `Booking` có các collection lazy kiểu List: passengers, tickets, payments. Đã có `BookingDetailResponse` và MapStruct `BookingMapper.toDetailResponse()`.
- `BookingRepository` hiện chỉ extends JpaRepository; chưa có query danh sách booking của user.
- `AppUser`: UUID tự sinh, `externalSubject` String unique, email, thông tin cá nhân, status; chưa có role.
- `AppUserService.requireActiveUser(UUID)` đã có; user không tồn tại trả 404, không active trả 403.
- `AppUserRepository`: có `existsByExternalSubject`, chưa có `findByExternalSubject`.
- `AppUserCreateRequest` hiện cho truyền `externalSubject`; khi auth thật phải lấy subject từ token đã xác thực, không tin client tự khai danh tính.
- `Payment`: provider, idempotencyKey, amount, status, failureReason, paidAt và timestamps; chưa có currency hay method riêng.
- Snapshot payment có UNIQUE `(booking_id, idempotency_key)`; idempotency_key NOT NULL.
- `Ticket` chưa có ticketCode.
- Enum hiện tại:
  - BookingStatus: PENDING, CONFIRMED, EXPIRED, CANCELLED.
  - TicketStatus: HELD, CONFIRMED, RELEASED.
  - PaymentStatus: PENDING, SUCCEEDED, FAILED, REFUNDED.
- `GlobalExceptionHandler` có handler Exception tổng quát; cần bổ sung xử lý request header thiếu/type mismatch thành 400, tránh bị gom thành 500.
- `application-dev.yaml`: Hibernate `ddl-auto: validate`, `open-in-view: false`; Flyway `baseline-on-migrate: true`, `baseline-version: 0`.
- Có dependencies Flyway, nhưng lúc kiểm tra chưa có thư mục `src/main/resources/db/migration` và migration SQL trong backend. SQL hiện nằm ngoài backend ở `db/`.
- Chưa có test nghiệp vụ booking/concurrency đáng kể được thấy trong test sources.

Đọc lại code khi bắt đầu chat mới vì người dùng có thể đã tự chỉnh sửa. Trong cuộc trao đổi này assistant chỉ đọc code và hướng dẫn; chưa triển khai role, các endpoint, auth hay Redis.

## 3. Quyết định về auth và role

Hướng đề xuất được người dùng tiếp tục thảo luận: Supabase Auth xác thực danh tính; Spring Boot + PostgreSQL quản lý quyền nghiệp vụ.

- Thêm `app_user.role` với USER/ADMIN; một user một role là đủ cho nhu cầu ban đầu.
- Dùng Java enum AppUserRole + `@Enumerated(EnumType.STRING)` và PostgreSQL VARCHAR + CHECK.
- Role mặc định USER, do backend gán khi tạo user. DTO tạo/cập nhật thông thường không cho tự chọn ADMIN.
- Hiện dùng `X-User-Id` để mock danh tính và đọc role từ database. Đây chưa phải authentication an toàn.
- Giữ `AppUser.id` UUID nội bộ và `externalSubject` để ánh xạ subject của IdP. Không cần bảng ánh xạ riêng cho một issuer/tenant.
- Dù Supabase subject cũng là UUID, nó không tự trùng `AppUser.id` đang tự sinh.
- Sau này: JWT được Spring Security xác thực -> lấy sub -> tìm AppUser theo externalSubject -> kiểm tra active/role/owner.
- Role DB được chuyển thành authority ROLE_USER/ROLE_ADMIN để dùng Spring Security; Spring không tự đọc cột role.
- RBAC kiểm tra vai trò; owner booking vẫn là kiểm tra quyền trên bản ghi tại service.
- Supabase có hỗ trợ custom claims/RBAC. Không nói rằng Supabase chỉ có thể xác thực. Ta chủ động chọn DB làm nguồn role để tránh đồng bộ quyền ở hai nơi.
- Claim `role: authenticated` mặc định của Supabase phục vụ PostgreSQL/RLS, không phải ADMIN nghiệp vụ.
- Nếu hỗ trợ nhiều issuer sau này, cần xét khóa định danh `(issuer, subject)`; chưa cần mở rộng lúc này.
- Chưa tích hợp hay cấu hình thực tế Supabase/Auth0 trong phiên trao đổi.

Tài liệu đã tham khảo:

- https://supabase.com/docs/guides/auth/passwords
- https://supabase.com/docs/guides/auth/signing-keys
- https://supabase.com/docs/guides/auth/jwts
- https://supabase.com/docs/guides/api/custom-claims-and-role-based-access-control-rbac
- https://auth0.com/docs/manage-users/access-control/configure-core-rbac/rbac-users/assign-roles-to-users
- https://auth0.com/docs/get-started/apis/enable-role-based-access-control-for-apis
- https://auth0.com/docs/manage-users/user-accounts/identify-users

## 4. Luồng nghiệp vụ cần giữ nhất quán

Nút frontend “Tiếp tục thanh toán” gọi API tạo booking hiện có để giữ ghế. Không gọi confirm booking ở bước này.

```text
Tạo booking -> Booking PENDING + Tickets HELD
  Thanh toán thành công -> Booking CONFIRMED + Tickets CONFIRMED
  User hủy              -> Booking CANCELLED + Tickets RELEASED
  Hết hạn               -> Booking EXPIRED   + Tickets RELEASED
```

- Phiên bản đầu chỉ hủy booking PENDING. Hủy booking đã trả tiền/hoàn tiền là luồng riêng sau này.
- Giữ ghế là dữ liệu HELD + deadline, không phải giữ transaction/database lock trong 15 phút.
- Deadline trôi qua không tự giải phóng ghế. Cần transaction đổi trạng thái sang RELEASED.
- Tất cả ticket của booking phải được xử lý; booking không mặc định chỉ có một ticket.
- Confirm là kết quả của payment thành công. Frontend không có quyền tự xác nhận một booking chưa thanh toán.

## 5. Các endpoint còn thiếu

Các path dưới đây được hiểu dưới prefix API `/api/v1` hiện tại. Contract người dùng đưa là minh họa, phải chuẩn hóa trước khi code.

### Booking

- GET `/bookings/{bookingId}`: X-User-Id; owner hoặc admin mock; detail DTO.
- GET `/bookings/me`: X-User-Id; query status/page/size/sort; summary DTO có phân trang. Admin gọi me vẫn chỉ thấy booking của chính mình.
- POST `/bookings/{bookingId}/cancel`: X-User-Id; body tùy chọn `{ "reason": "Change of plan" }`. Nếu nhận reason cần quyết định lưu ở đâu; model hiện chưa có.
- POST `/bookings/{bookingId}/confirm`: yêu cầu ban đầu là nội bộ/payment flow. Đề xuất chỉ cần method service nội bộ; chỉ giữ endpoint nếu có nhu cầu caller nội bộ cụ thể và bảo vệ thích hợp.

### Payment

- POST `/bookings/{bookingId}/payments`: owner; tạo PENDING; server tính amount theo booking và đối chiếu nếu client gửi amount.
- GET `/payments/{paymentId}`: owner qua booking hoặc admin.
- GET `/bookings/{bookingId}/payments`: owner hoặc admin; chốt pagination/response theo nhu cầu thực tế.
- POST `/payments/{paymentId}/mock-success`: chỉ dev + admin mock; đổi payment hiện có, không tạo mới; success lặp phải an toàn.

Khác biệt cần xử lý trước khi code:

- Tài liệu dùng SUCCESS, code dùng SUCCEEDED: ưu tiên tên canonical hiện tại hoặc migration đổi có chủ đích.
- Request có method MOCK_CARD nhưng model dùng provider: chốt hai khái niệm, không map ngầm nếu không cùng nghĩa.
- Request có currency VND nhưng model chưa có currency: chốt VND cố định hay thêm field có migration/validation.
- Response success dùng ticketId đơn là chưa phù hợp: dùng ticketIds hoặc booking detail.
- Thiết kế Idempotency-Key: cùng key/cùng payload trả payment cũ; cùng key/khác payload bị từ chối. Có unique constraint hỗ trợ theo booking.
- Ngăn nhiều payment attempts cùng xác nhận một booking; phân biệt retry tạo payment với retry xử lý success.

### Ticket

- GET `/tickets/{ticketId}`: owner qua booking hoặc admin.
- GET `/tickets/me`: status/page/size/sort, thuộc actor qua booking.user.
- GET `/tickets/by-code/{ticketCode}`: cần thêm code unique vì entity hiện chưa có. Bản đầu vẫn kiểm tra owner/admin; public code không tự cấp quyền xem PII.

## 6. Roadmap theo mốc

### Mốc A — Schema và actor mock

1. Kiểm tra Flyway history trong DB dev, schema thực tế và các constraint quan trọng.
2. Thêm role qua migration mới, enum/entity/mapper/service tương ứng.
3. Service gán USER khi tạo user; mapper bỏ qua role từ input; response có thể trả role để test.
4. Tạo user dev thường/admin; giữ kiểm tra active và helper owner/admin dùng lại.

Hoàn thành khi role lưu đúng và quyền mock kiểm chứng được.

Lưu ý Flyway:

```sql
SELECT to_regclass('public.flyway_schema_history');
-- Nếu bảng tồn tại:
SELECT installed_rank, version, description, type, success
FROM public.flyway_schema_history
ORDER BY installed_rank;
```

- Chưa xác minh history DB nên không chốt cứng version migration.
- Nếu chưa có history hoặc chỉ baseline 0, có thể dùng V1 cho thay đổi role trên schema đã tồn tại.
- Nếu có migration cũ, tìm lại file và bảo toàn history; không sửa migration đã chạy.
- `baseline-on-migrate` không dựng schema trống. Migration ALTER TABLE thêm role chỉ chạy được nếu app_user đã có. Cần chuẩn hóa baseline/schema migrations riêng để test DB mới dựng được toàn bộ schema.

SQL dự kiến thêm role:

```sql
ALTER TABLE app_user
    ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER';

ALTER TABLE app_user
    ADD CONSTRAINT ck_app_user_role
    CHECK (role IN ('USER', 'ADMIN'));
```

### Mốc B — Hai GET booking

1. Detail: require active actor -> tìm booking -> kiểm tra owner/admin -> map DTO trong read-only transaction.
2. Me: query userId + status trong DB, dùng summary DTO; phân trang, giới hạn size, allowlist sort; default createdAt DESC + id.
3. Chuẩn hóa lỗi header thiếu, UUID sai, pagination/sort sai.
4. Tránh mapper list tải passengers/tickets gây N+1. Không fetch join đồng thời hai List collections một cách máy móc vì nguy cơ multiple bag fetch/cartesian product.

Hoàn thành khi phân quyền, filter, sort, pagination và lỗi request đúng.

### Mốc C — Cancel, expiry và concurrency

1. Cancel PENDING và release tickets trong cùng transaction; cancel lặp phải an toàn.
2. Scheduled job hết hạn PENDING -> EXPIRED, HELD -> RELEASED. Xử lý theo batch và transaction phù hợp.
3. Chọn cách phối hợp concurrency trước payment: đề xuất khóa booking bằng pessimistic write trong transaction ngắn cho cancel/expire/payment success; tất cả luồng dùng cùng quy ước/thứ tự khóa.
4. Sau khi lấy khóa phải đọc lại status và deadline. Đảm bảo deadline được kiểm tra tại thời điểm xử lý phù hợp, không chỉ trước lúc chờ khóa.
5. Exclusion constraint bảo vệ đặt ghế chồng chặng; không mặc định thêm Redis locks.
6. Job chạy trễ không cho phép payment xác nhận booking đã hết hạn. Ghế hết hạn chỉ được tái sử dụng sau khi release được commit; có thể bổ sung cleanup khi đặt nếu cần giảm độ trễ.

Hoàn thành bằng integration test trên PostgreSQL thật/test instance (không chỉ mock repository):

- Cùng ghế/chặng giao nhau không cùng đặt thành công.
- Cùng ghế/chặng không giao nhau vẫn đặt được.
- Cancel/expiry giải phóng ghế; retry không phá trạng thái.

### Mốc D — Payment và confirm

1. Chuẩn hóa contract so với model như mục 5.
2. Tạo payment + idempotency, GET payment/list.
3. Mock success với dev gate và admin mock.
4. Method nội bộ phối hợp payment SUCCEEDED, booking CONFIRMED, toàn bộ tickets CONFIRMED trong cùng transaction.
5. Dùng quy ước locking từ mốc C cho mọi chuyển trạng thái liên quan.

Hoàn thành khi kiểm thử retry success, nhiều attempts, success cạnh tranh cancel/expire; không có trạng thái booking hủy nhưng ticket confirmed.

Khi tích hợp thanh toán thật: webhook, đối soát, tiền đến muộn và refund là phần mở rộng. Không giả định transaction DB có thể rollback tiền đã thu bên ngoài.

### Mốc E — Ticket API

Viết detail/me, thêm code unique và by-code nếu cần. Owner dựa vào booking.user, không dựa vào người có tên trên vé. Kiểm tra PII và phân trang đúng quyền.

### Mốc F — Auth thật

1. Tích hợp Supabase Auth nếu người dùng tiếp tục chọn hướng này; quyết định chưa được triển khai.
2. Spring Security xác thực access token, ánh xạ sub -> externalSubject.
3. Provision user nội bộ an toàn với role USER; xử lý trùng subject do request đồng thời và thông tin profile bắt buộc.
4. Map role DB sang authorities; bảo vệ API admin và giữ owner checks.
5. Bỏ header mock ngoài môi trường dev; không cho body tự quyết định externalSubject/role.

Hoàn thành khi không thể giả danh bằng X-User-Id; invalid token bị chặn; owner/admin đúng.

### Mốc G — Baseline tải, Redis rate limit, rồi waiting room

1. Đo tải đại diện: tìm chuyến, tạo booking, payment mock; latency/throughput/error rate/DB pool/contention.
2. Redis rate limit theo user/IP tùy endpoint, có TTL và cập nhật atomic; đo lại với cùng workload.
3. Waiting room là mốc mở rộng nếu có mục tiêu tải cụ thể, không chặn hoàn thành nghiệp vụ.
4. Phân biệt sức chứa hàng chờ, số người đang được phép đặt vé và tốc độ admission.
5. Không bịa một con số tối đa trước load test. Redis admission kiểm soát tải, PostgreSQL vẫn bảo vệ tính đúng đắn ghế.

## 7. Bước bắt đầu cho chat mới

Đọc AGENTS.md và tài liệu này, kiểm tra code hiện tại đã thay đổi gì, rồi tập trung **mốc A và B**:

> Hướng dẫn tôi từng bước thêm role qua Flyway đúng database hiện tại, sau đó viết GET booking detail và GET bookings/me có status/page/size/sort. Giải thích vị trí sửa và lý do theo codebase. Chưa triển khai payment, Supabase hoặc Redis trong cùng một lượt.

Nếu người dùng yêu cầu trực tiếp triển khai, thực hiện đúng phạm vi họ yêu cầu và kiểm thử phù hợp. Không coi tài liệu kế hoạch này là xác nhận rằng các tính năng đã hoàn thành.
