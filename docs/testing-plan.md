# Kế hoạch kiểm thử Railway Booking System

## Mục tiêu

Xây dựng bộ kiểm thử vừa sức với mức intern/fresher nhưng có giá trị thực tế cho portfolio. Ưu tiên chứng minh:

1. Quy tắc nghiệp vụ booking hoạt động đúng.
2. PostgreSQL/JPA lưu và truy vấn dữ liệu đúng với schema thật.
3. Nhiều request cạnh tranh không tạo dữ liệu booking/ghế sai.
4. API trả đúng response và lỗi cho client.

JUnit là nền tảng chạy test. Mockito giúp cô lập dependency trong unit test. Hai công cụ này bổ sung cho nhau, không thay thế lẫn nhau. Test concurrency cần PostgreSQL thật; không thể dùng Mockito để chứng minh database lock hoặc transaction hoạt động.

## Tình trạng hiện tại cần lưu ý

- Backend đã có `spring-boot-starter-test`, cung cấp JUnit Jupiter và Mockito; dependency `junit-jupiter-api` khai báo riêng hiện tại có thể dư thừa.
- Test hiện tại chủ yếu là `ProjectBackendApplicationTests.contextLoads()`.
- `application.yaml` đang bật profile `dev`; `application-test.yaml` hiện chỉ là nội dung comment và cấu hình H2 cũng chưa có dependency H2.
- Schema dùng PostgreSQL-specific enum (`NAMED_ENUM`) và Flyway. Vì vậy các test repository/concurrency nên chạy với PostgreSQL, không nên dựa vào H2 để kết luận query hoặc concurrency đúng.
- Unit test không cần kết nối database. Dùng `@ExtendWith(MockitoExtension.class)`, không dùng `@SpringBootTest` cho loại test này.

## Nguyên tắc chọn công cụ

| Loại kiểm thử | Công cụ | Kết nối database? | Mục đích |
|---|---|---:|---|
| Unit test service | JUnit + Mockito | Không | Kiểm tra quyết định nghiệp vụ, nhanh và cô lập |
| Repository integration test | JUnit + Spring Data JPA + PostgreSQL | Có | Kiểm tra JPQL, mapping, constraint, count query và transaction |
| API slice test | JUnit + MockMvc + Mockito | Không | Kiểm tra routing, binding, validation, JSON và HTTP status |
| API integration test | JUnit + MockMvc + PostgreSQL | Có | Kiểm tra luồng qua controller, service, repository và DB |
| Concurrency integration test | JUnit + ExecutorService + PostgreSQL | Có | Kiểm tra nhiều transaction thật cùng tranh chấp một tài nguyên |
| Load/performance test | k6 (để phase sau, tùy chọn) | Gọi API đang chạy | Đo throughput, latency và error rate; không phải mục tiêu ban đầu |

## Phase 0 — Chuẩn bị môi trường test

**Mục đích:** Không để test vô tình kết nối hoặc ghi vào database dev.

**Việc cần làm:**

- Tạo cấu hình riêng cho profile `test`; mọi test tích hợp phải chỉ rõ profile này.
- Không dùng thông tin kết nối trong `.env` dev cho test.
- Chọn PostgreSQL riêng cho test. Khuyến nghị Testcontainers ở test scope để mỗi lần chạy có môi trường cô lập, cùng PostgreSQL và cùng migration. Nếu Docker chưa sẵn có, có thể dùng database PostgreSQL test riêng, miễn database đó không phải dev/prod.
- Giữ Flyway bật để test dùng schema migration thật; cấu hình Hibernate validate schema thay vì tự tạo schema khác với ứng dụng.
- Chuẩn bị factory/helper tạo dữ liệu fixture có thể đọc được: route, vehicle, trip, section, seat. Ưu tiên tạo fixture qua repository hoặc builder test, không phụ thuộc dữ liệu mock hiện tại trong database.
- Chạy `./mvnw test` (Windows: `mvnw.cmd test`) sau khi cấu hình. Đảm bảo lệnh có thể chạy lặp lại và không phụ thuộc trạng thái DB dev.

**Tương tác database:** Không có ở unit test. Phase này chỉ tạo đường kết nối riêng cho các phase tích hợp.

**Hoàn thành khi:** Test unit chạy offline; test DB chỉ kết nối đúng PostgreSQL dành riêng cho test.

## Phase 1 — Unit test quy tắc nghiệp vụ

**Mục đích:** Kiểm tra các quyết định của service mà không cần Spring context hay PostgreSQL.

**Công cụ:** JUnit Jupiter + Mockito (`@ExtendWith(MockitoExtension.class)`). Mock repository/gateway bên dưới service; dùng `ArgumentCaptor` để xác nhận đối tượng lưu khi cần. Không mock chính service đang test.

**Ưu tiên test khi booking workflow được triển khai:**

- Trip không tồn tại → trả lỗi not found.
- Trip đã hủy, chưa mở bán hoặc đã đóng bán → từ chối booking theo rule đã định nghĩa.
- Ghế không thuộc trip/không khả dụng → từ chối, không lưu booking.
- Booking hợp lệ → lưu đúng người dùng, trip, ghế, trạng thái và số tiền.
- Cùng idempotency key được gửi lại → trả kết quả cũ hoặc hành vi đã quy định, không tạo booking mới.
- Hủy booking: chỉ hủy được ở trạng thái cho phép; cập nhật trạng thái và giải phóng ghế theo rule.
- Lỗi repository hoặc xung đột unique được chuyển thành lỗi nghiệp vụ/API dễ hiểu.

**Test được gì:** Nhánh điều kiện, trạng thái, mapping quyết định và tương tác giữa service với repository.

**Không test được gì:** JPQL thật, transaction, PostgreSQL enum, locking, race condition hay hiệu năng. Mockito trả kết quả giả nên không dùng các test này làm bằng chứng database concurrency đúng.

**Không cần test mọi getter/setter hoặc mọi dòng chỉ để tăng coverage.** Ưu tiên test hành vi có hậu quả nghiệp vụ.

## Phase 2 — Repository và persistence integration test

**Mục đích:** Bắt lỗi chỉ xuất hiện khi Hibernate tạo SQL và PostgreSQL chạy query.

**Công cụ:** JUnit + `@DataJpaTest` + PostgreSQL test database/Testcontainers. Không mock repository. Dùng migration thật và `@AutoConfigureTestDatabase(replace = NONE)` khi dùng PostgreSQL bên ngoài Spring embedded DB.

**Các test ưu tiên:**

- `TripRepository.searchTrips`: trả tất cả khi filter null; lọc riêng từng `tripCode`, `routeId`, `vehicleId`, `status`, khoảng `departureAt`; kết hợp nhiều filter.
- Kiểm tra page content, thứ tự sort, total elements và `countQuery` cùng lọc đúng một tập dữ liệu.
- Giá trị filter null phải chạy được với PostgreSQL enum/UUID/timestamp, tránh lỗi suy luận kiểu bind parameter như lỗi `lower(bytea)` và `could not determine data type` đã gặp.
- Các constraint quan trọng: unique trip code, foreign key, check constraint. Kiểm tra cả trường hợp DB từ chối dữ liệu không hợp lệ.
- Query có liên quan tới quan hệ LAZY/projection phải map đủ field response mà không phát sinh lỗi.

**Tương tác database:** Có. Mỗi test tạo fixture trong DB test riêng. Có thể rollback test transaction thông thường; test concurrency sẽ dùng cách dọn dữ liệu khác và được mô tả ở Phase 5.

**Lưu ý:** Đây là phase bắt lỗi JPQL. `mvnw compile` chỉ biên dịch Java, không chứng minh PostgreSQL thực thi query thành công.

## Phase 3 — API/controller test

**Mục đích:** Kiểm tra hợp đồng API mà frontend/client nhìn thấy.

### 3A. Web slice không kết nối DB

**Công cụ:** `@WebMvcTest`, MockMvc, Mockito mock service.

Kiểm tra:

- Endpoint và HTTP method đúng.
- Query params UUID, enum, timestamp, page/size/sort được bind đúng; param sai định dạng trả 400.
- `@Valid` từ chối request thiếu/sai dữ liệu; response lỗi có format ổn định.
- Status code, JSON field names và response page metadata đúng.
- Service ném not found/conflict thì GlobalExceptionHandler trả status/body tương ứng.

MockMvc không mở cổng HTTP thật và test này không xác nhận repository/DB.

### 3B. API integration (làm sau khi 3A ổn định)

Gọi MockMvc qua Spring context thật với PostgreSQL test để kiểm tra một luồng từ HTTP đến DB. Chỉ cần một số luồng đại diện như xem trip có filter, tạo/cập nhật station hoặc booking thành công/thất bại; không cần lặp mọi tổ hợp đã được repository/service test bao phủ.

**Tương tác database:** 3A không có; 3B có.

## Phase 4 — CRUD và ràng buộc dữ liệu

**Mục đích:** Bao phủ thao tác quản trị CRUD đang có và các quan hệ giữa station/route/vehicle/trip/seat.

**Chia trách nhiệm test:**

- Service unit test cho rule: trùng code, field PATCH không gửi thì giữ nguyên, không cho xóa tài nguyên đang được tham chiếu.
- Repository integration test cho unique/FK/check/index/query semantics.
- API slice test cho validation và status code.
- Một vài API integration test cho đường đi đầy đủ.

Không tạo unit test cho CRUD thuần nếu không có logic cần bảo vệ; tập trung các nhánh validation và lỗi dữ liệu.

**Tương tác database:** Chỉ test repository/API integration mới kết nối DB.

## Phase 5 — Concurrency correctness test

**Mục đích:** Chứng minh invariant nghiệp vụ vẫn đúng khi nhiều request tranh cùng một ghế/tài nguyên.

**Công cụ:** JUnit + PostgreSQL test database + `ExecutorService` và `CountDownLatch`/`CyclicBarrier` để bắt đầu requests gần đồng thời. Gọi service Spring thật để transaction proxy hoạt động. Không mock repository và không thêm `Thread.sleep` làm cơ chế đồng bộ.

**Kịch bản đề xuất khi booking/hold seat đã có:**

1. Tạo một trip và một ghế còn trống trong PostgreSQL test.
2. Khởi chạy N task ở các thread riêng, mỗi task gọi service đặt cùng ghế và chờ barrier rồi cùng tiếp tục.
3. Thu toàn bộ kết quả; kỳ vọng đúng số thành công theo rule (thường là một), các request còn lại nhận conflict/seat unavailable.
4. Đọc lại DB sau khi tất cả transaction hoàn tất: chỉ có một booking/ticket hợp lệ cho tài nguyên đó; trạng thái ghế không mâu thuẫn; không còn transaction dở dang.
5. Chạy lại nhiều lần với cùng fixture mới để phát hiện flaky race.

**Rất quan trọng về transaction:** Không bọc toàn bộ test concurrency trong một transaction test duy nhất. Mỗi thread phải đi qua một transaction service riêng; nếu không, test có thể không mô phỏng các request độc lập. Dùng DB test cô lập và xóa fixture sau khi chạy.

**Báo cáo kết quả:** Ghi N request, số thành công/thất bại, số tài nguyên bị đặt trùng và số lần chạy. Đây là phép đo correctness dưới concurrency, chưa phải benchmark hiệu năng.

## Phase 6 — k6 tùy chọn, chỉ khi đã có luồng ổn định

Không cần ưu tiên ở giai đoạn fresher nếu k6 đang làm phân tán thời gian học. Sau khi Phase 5 ổn, có thể thêm một workload nhỏ gọi API booking với ramp-up vừa phải. Lưu workload, cấu hình máy, PostgreSQL, số VU/thời lượng, p95/p99, throughput và error rate. So sánh trước/sau cùng điều kiện; không tuyên bố cải thiện nếu chưa có phép đo lặp lại.

## Thứ tự triển khai ngắn gọn

1. Cô lập profile/database test (Phase 0).
2. Viết unit test cho service có rule thật (Phase 1).
3. Viết PostgreSQL test cho JPQL và constraints, bắt đầu với `TripRepository` (Phase 2).
4. Viết controller slice tests cho binding/validation/errors (Phase 3A).
5. Khi booking hoàn chỉnh, viết unit test rules booking rồi concurrency integration test (Phase 1 + Phase 5).
6. Chỉ sau đó cân nhắc API integration và k6 (Phase 3B + Phase 6).

## Cách trình bày trung thực trên CV

Chỉ điền con số sau khi test đã chạy được lặp lại:

- “Viết JUnit/Mockito unit tests cho các rule booking, cancellation và idempotency.”
- “Dùng PostgreSQL integration tests kiểm tra JPQL, constraints và xử lý tranh chấp ghế; N request đồng thời tạo tối đa một booking hợp lệ.”
- Nếu có k6 sau này: ghi workload, môi trường và số đo latency/error/throughput; không dùng số unit test để tuyên bố hệ thống chịu tải.

## Tiêu chí dừng hợp lý cho portfolio

- Các rule nghiệp vụ quan trọng có unit test rõ ràng.
- Query/constraint quan trọng được chạy trên PostgreSQL test database.
- Có ít nhất một test concurrency chứng minh invariant booking khi chức năng này hoàn chỉnh.
- Test chạy bằng một lệnh Maven, không đọc/ghi database dev.
- Không đặt mục tiêu coverage 100%; dùng coverage để tìm vùng logic quan trọng còn thiếu test, không chạy theo phần trăm.
