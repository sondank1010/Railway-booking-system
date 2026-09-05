# Railway & Bus Booking System — Full Project Roadmap

> **Project chốt:** Railway & Bus Booking System  
> **Kiến trúc:** Modular Monolith  
> **Backend:** Java + Spring Boot + Spring Data JPA/Hibernate  
> **Database:** PostgreSQL  
> **Redis:** Waiting Room + cache/rate limiting + 1–2 use case nâng cao  
> **Auth:** Keycloak  
> **Testing:** JUnit + Mockito + MockMvc + Testcontainers + k6; JMeter là optional  
> **Messaging:** KHÔNG dùng RabbitMQ  
> **Scheduler:** Spring Scheduler cho expiration/cleanup  
> **Realtime:** WebSocket cho notification/chat  
> **NoSQL:** PostgreSQL JSONB trước; MongoDB không phải core requirement  
> **Payment:** Stripe test/sandbox ở mức đơn giản  
>
> **Mục tiêu:** Không biến project thành "nhồi công nghệ". Điểm mạnh là **CRUD thực tế → SQL nâng cao → concurrency → Redis → scheduler → security → testing/load testing → performance benchmark**.

---

# 0. Executive Summary

Project này được thiết kế để khác với TicketRush.

### TicketRush trước đây

```text
Flash-sale / ticket rush
        ↓
Redis Virtual Waiting Room
        ↓
Redis queue
        ↓
High contention
        ↓
Pessimistic locking
```

### Project Railway & Bus mới

```text
Normal booking business
        ↓
Advanced CRUD
        ↓
PostgreSQL / SQL optimization
        ↓
Concurrency correctness
        ↓
Redis Waiting Room
        ↓
Redis cache / rate limiting / idempotency
        ↓
Scheduler / expiration
        ↓
Security
        ↓
Testing
        ↓
k6 performance benchmark
```

Điểm khác biệt quan trọng:

> **Redis Waiting Room vẫn giữ**, vì đây là một feature quan trọng đã có giá trị từ TicketRush, nhưng project mới sẽ dùng Redis thêm cho các bài toán khác để chứng minh hiểu Redis chứ không chỉ biết queue.

---

# 1. Architecture Tree

```text
                         Railway & Bus Booking System
                                      │
             ┌────────────────────────┼─────────────────────────┐
             ↓                        ↓                         ↓
         REST API                  WebSocket                Scheduler
             │                        │                         │
             │                  Live Notification              │
             │                  Chat                            │
             ↓                        │                         │
          Security                    │                    Scheduled Jobs
             │                        │                         │
       ┌─────┴─────┐                  │              ┌──────────┼──────────┐
       ↓           ↓                  │              ↓          ↓          ↓
   Keycloak   Authorization           │          Expire      Trip      Cleanup
       │                              │          Booking     Status      Data
       └──────────────┐               │             │
                      ↓               │             ↓
                  Controller ─────────┘        PostgreSQL
                      │                            │
                      ↓                            │
                   Service                        │
                      │                            │
              ┌───────┴────────┐                  │
              ↓                ↓                  ↓
          Business         Redis              Advanced SQL
           Logic              │                  │
                              │          ┌───────┼────────┐
                     ┌────────┼────────┐ ↓       ↓        ↓
                     ↓        ↓        ↓ Index Transaction Locking
                  Waiting   Cache   Rate           │      │
                   Room              Limit          ↓      ↓
                     │        │        │        Constraint
                     │        │        │
                     └────────┴────────┘
                              │
                              ↓
                         PostgreSQL
                       Source of Truth
```

---

# 2. Phase 0 — Project Scope & Domain

## 2.1. Domain

Core entities:

```text
User
Role

Station
Route
RouteStop

Vehicle
 ├── Bus
 └── Train

Seat

Trip

Booking
BookingSeat

Payment

Notification
```

Có thể thêm:

```text
PricingRule
AuditLog
```

sau khi core ổn định.

---

# 3. Phase 1 — Database First

Đúng với hướng:

```text
Database
   ↓
API
   ↓
Security
```

Database phải được thiết kế trước khi viết controller.

## 3.1. Quan hệ chính

```text
Route
  │
  └── RouteStop ─── Station

Route
  │
  └── Trip ─── Vehicle
                  │
                  └── Seat

User
  │
  └── Booking ─── Trip
        │
        └── BookingSeat ─── Seat

Booking
  │
  └── Payment
```

---

# 4. CRUD — Không chỉ là CRUD cơ bản

## 4.1. CRUD core

### Admin

- User
- Station
- Route
- Vehicle
- Seat
- Trip

### Customer

- Search trips
- View trip details
- View available seats
- Create booking
- View booking
- Cancel booking

---

# 5. CRUD nâng cao

Mục tiêu không phải chỉ có:

```text
POST
GET
PUT
DELETE
```

Mà phải có:

## Pagination

```http
GET /trips?page=0&size=20
```

## Sorting

```http
GET /trips?sort=departureTime,asc
```

## Filtering

```http
GET /trips?origin=HAN&destination=DAD
```

## Search

```http
GET /trips/search
```

## DTO

Không expose Entity trực tiếp:

```text
Entity
 ↓
Service
 ↓
DTO
 ↓
Controller
```

## Validation

```text
@NotNull
@NotBlank
@Positive
@Future
@Size
```

## Global Exception Handling

```java
@RestControllerAdvice
```

Ví dụ:

```text
TripNotFoundException
SeatNotAvailableException
BookingNotFoundException
InvalidBookingException
```

---

# 6. SQL Advanced — Priority cao

Đây là một trong những phần ăn điểm nhất.

## 6.1. Constraint

Dùng database để enforce business invariants.

```text
PRIMARY KEY
FOREIGN KEY
UNIQUE
NOT NULL
CHECK
```

Ví dụ:

```sql
UNIQUE (trip_id, seat_id)
```

để tránh cùng một seat/trip được booking trùng.

---

# 7. Indexing

Không index tất cả column.

Nguyên tắc:

> **Index dựa trên query pattern thực tế.**

Ví dụ query:

```sql
SELECT ...
FROM trip
WHERE route_id = ?
AND departure_time >= ?
ORDER BY departure_time;
```

Có thể cần:

```sql
CREATE INDEX idx_trip_route_departure
ON trip(route_id, departure_time);
```

## Index có thể có

```text
trip(route_id)
trip(departure_time)
trip(route_id, departure_time)
booking(user_id)
booking(trip_id)
route_stop(route_id, sequence)
```

Tùy workload thực tế.

---

# 8. EXPLAIN ANALYZE

Đây là phần **rất nên làm**.

Không chỉ nói:

> "Index làm query nhanh hơn."

Mà phải chứng minh:

```text
Query
  ↓
EXPLAIN ANALYZE
  ↓
Before index
  ↓
Execution time / plan
  ↓
Add index
  ↓
EXPLAIN ANALYZE
  ↓
After index
```

Ví dụ benchmark:

```text
Before:
p95 = 850 ms

After:
p95 = 240 ms
```

Con số chỉ là ví dụ; phải đo bằng workload thực tế.

---

# 9. N+1 Query

Đây là một vấn đề Hibernate rất đáng test.

Ví dụ:

```text
GET trips
   ↓
1 query Trip
   ↓
N queries Route
```

Thành:

```text
1 + N queries
```

Cần kiểm tra bằng SQL logging / Hibernate statistics / profiler.

Giải pháp tùy trường hợp:

```text
JOIN FETCH
EntityGraph
DTO projection
batch fetching
```

Không dùng `EAGER` một cách mù quáng.

---

# 10. Pagination & SQL Performance

Không trả hàng nghìn record:

```text
GET /trips
```

mà:

```text
GET /trips?page=0&size=20
```

Sau đó benchmark:

```text
10 records
100 records
10,000 records
100,000 records
```

---

# 11. Multi-schema — Có nên dùng?

### Không cần chia schema ngay từ đầu.

Project này là modular monolith, không phải microservice.

Ví dụ đơn giản:

```text
public
 ├── users
 ├── trips
 ├── bookings
 └── payments
```

là đủ.

## Khi nào multi-schema đáng dùng?

Nếu domain lớn và muốn boundary rõ:

```text
identity.users
booking.bookings
booking.booking_seats
transport.trips
transport.vehicles
payment.payments
```

Ưu điểm:

- boundary rõ
- permissions riêng
- giảm khả năng module truy cập bừa vào bảng module khác
- chuẩn bị tốt hơn cho việc tách service sau này

Nhược điểm:

- migration phức tạp hơn
- query/JPA mapping phức tạp hơn
- transaction cross-schema vẫn cần quản lý
- không tạo thêm performance thần kỳ

### Recommendation

**Phase đầu:** một schema `public`.

**Nếu project lớn lên:** có thể chuyển thành:

```text
identity
transport
booking
payment
```

Multi-schema là **architectural organization**, không phải performance optimization.

---

# 12. Phase 2 — API Layer

Sau database:

```text
Controller
   ↓
Service
   ↓
Repository
   ↓
PostgreSQL
```

## API groups

```text
/api/auth
/api/users
/api/stations
/api/routes
/api/vehicles
/api/trips
/api/seats
/api/bookings
/api/payments
/api/notifications
```

---

# 13. Service Layer

Business logic không nằm trong Controller.

Sai:

```text
Controller
 ├── validate
 ├── calculate price
 ├── check seat
 ├── create booking
 └── save DB
```

Đúng:

```text
Controller
   ↓
BookingService
   ↓
Business logic
   ↓
Repository
```

---

# 14. Design Patterns

Teacher yêu cầu design patterns.

Không nhồi pattern.

## Factory

```text
VehicleFactory
      │
 ┌────┴────┐
 ↓         ↓
Bus       Train
```

## Strategy

Phù hợp nhất cho pricing:

```text
PricingStrategy
      │
 ┌────┼───────────┐
 ↓    ↓           ↓
Bus  Train    Dynamic
```

## State

Booking:

```text
PENDING
  ↓
CONFIRMED
  ↓
COMPLETED

PENDING
  ↓
CANCELLED
```

Nếu state logic phức tạp thì dùng State pattern.

## DTO

API boundary.

## Repository

Data access abstraction.

---

# 15. Phase 3 — Race Condition / Concurrency

## 15.1. Bài toán

Hai user:

```text
User A ──┐
         ├── Seat A1
User B ──┘
```

Cả hai request gần như đồng thời.

Nếu code:

```java
if (seat.isAvailable()) {
    book();
}
```

thì có race condition.

---

# 16. Race Condition xảy ra ở nhiều tầng

```text
HTTP concurrent requests
        ↓
Application check-then-act
        ↓
Transaction isolation
        ↓
Database row locking
        ↓
Database constraint
```

Mỗi tầng giải quyết một phần.

---

# 17. Transaction

Booking cần transaction:

```java
@Transactional
public Booking createBooking(...) {
    ...
}
```

Một booking có thể gồm:

```text
Check trip
Check seats
Lock seats
Create booking
Create booking seats
Update status
```

Nếu lỗi:

```text
ROLLBACK
```

Nhưng:

> `@Transactional` không tự động loại bỏ race condition.

---

# 18. Pessimistic Lock — cho Seat Booking

Đây là lựa chọn chính.

Ví dụ:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
```

Flow:

```text
Request A
   ↓
@Transactional
   ↓
PESSIMISTIC_WRITE
   ↓
Lock Seat A1
   ↓
Book
   ↓
Commit
```

Trong lúc đó:

```text
Request B
   ↓
same Seat A1
   ↓
wait/fail according to lock strategy
```

### Vì sao?

Seat booking có contention cao.

Nếu 100 người cùng tranh một seat:

```text
Pessimistic locking
```

là cách trực tiếp để serialize access ở database.

---

# 19. Optimistic Lock — dùng ở đâu?

Không cần pessimistic lock cho mọi entity.

Dùng:

```java
@Version
private Long version;
```

cho những resource có contention thấp hơn, ví dụ:

```text
Trip
Vehicle
Schedule
Admin-managed entity
```

Flow:

```text
Version = 5

A reads 5
B reads 5

A updates → 6

B updates with expected version 5
       ↓
conflict
```

---

# 20. Kết luận locking

### Seat booking

```text
Pessimistic Lock
+
Transaction
+
DB constraint
```

### General CRUD / admin update

```text
Optimistic Lock (@Version)
```

Không dùng một loại lock cho tất cả.

---

# 21. Database Constraint = Final Safety Net

Ví dụ:

```sql
UNIQUE(trip_id, seat_id)
```

Nếu application logic bị bug:

```text
Request A → INSERT
Request B → INSERT
```

DB vẫn chặn request B.

Đây là defense-in-depth:

```text
Business logic
       +
Transaction
       +
Locking
       +
Constraint
```

---

# 22. Phase 4 — Redis

Redis trong project này có **hai nhóm vai trò**:

```text
Redis
 ├── Waiting Room
 ├── Cache
 ├── Rate Limiting
 ├── Idempotency
 └── Temporary state / TTL
```

Không dùng Redis làm source of truth.

---

# 23. Redis Feature #1 — Virtual Waiting Room

### Giữ lại từ TicketRush

Đây là feature quan trọng.

Khi traffic tăng:

```text
                ┌── User 1
                ├── User 2
Users ──────────┼── User 3
                ├── ...
                └── User N
                      ↓
                Redis Waiting Room
                      ↓
                 Active Users
                      ↓
                Booking system
```

Redis có thể dùng:

```text
Sorted Set (ZSET)
```

để giữ queue order.

Ví dụ:

```text
waiting-room:trip:{tripId}
```

Score:

```text
timestamp / sequence
```

Worker/Scheduler định kỳ:

```text
Queue
 ↓
Move top N users
 ↓
Active set
```

### Tại sao thiết thực?

Nếu một chuyến cực hot:

```text
Hanoi → Da Nang
Friday 18:00
```

hàng nghìn người có thể cùng refresh/search/booking.

Waiting room giúp giới hạn số người được vào booking flow cùng lúc.

---

# 24. Redis Waiting Room khác với Seat Lock

Rất quan trọng:

```text
Redis Waiting Room
        ↓
Who is allowed to enter
```

Database lock:

```text
Pessimistic Lock
        ↓
Who gets the actual seat
```

Hai vấn đề khác nhau.

```text
Redis
= traffic admission

PostgreSQL
= seat ownership
```

---

# 25. Redis Feature #2 — Cache

Đây là use case **nên thêm** vì khác TicketRush.

Cache dữ liệu đọc nhiều:

```text
Station
Route
Vehicle
Trip metadata
```

Flow:

```text
GET /routes
      ↓
Redis?
   ↙     ↘
 HIT     MISS
  ↓       ↓
return  PostgreSQL
          ↓
        Redis
```

Khi update:

```text
Admin update route
      ↓
DB update
      ↓
Evict Redis cache
```

Spring Cache:

```java
@Cacheable
@CacheEvict
```

---

# 26. Redis Feature #3 — Rate Limiting

Đây là feature rất phù hợp.

Ví dụ:

```text
/login
/trips/search
/bookings
```

Redis counter:

```text
rate-limit:user:123
```

TTL:

```text
60 seconds
```

Ví dụ policy:

```text
100 requests/minute
```

Vượt:

```http
429 Too Many Requests
```

### Tại sao Redis?

Counter + TTL là workload Redis xử lý rất tốt.

---

# 27. Redis Feature #4 — Idempotency

Đây là **feature nâng cao rất đáng thêm**.

Booking request:

```http
POST /bookings
Idempotency-Key: abc123
```

Redis lưu:

```text
idempotency:abc123
```

Flow:

```text
Request 1
   ↓
process booking
   ↓
save result

Request 2
same Idempotency-Key
   ↓
Redis detects existing key
   ↓
return previous result
```

Giải quyết:

```text
Double click
Network retry
Frontend retry
Payment callback retry
```

### Vì sao phù hợp project?

Booking/payment là những operation mà duplicate request rất nguy hiểm.

**Recommendation: NÊN LÀM.**

---

# 28. Redis Feature #5 — Temporary Seat Hold

Có thể làm thêm nếu muốn nâng cấp.

User chọn seat:

```text
A1
 ↓
Redis
 ↓
TTL = 5 minutes
```

Ví dụ:

```text
seat-hold:{tripId}:{seatId}
```

Frontend:

```text
You have 04:59 remaining
```

Hết TTL:

```text
Redis key expires
       ↓
seat có thể được chọn lại
```

### Nhưng:

Redis hold **không phải source of truth**.

Final booking vẫn phải:

```text
Redis
 ↓
PostgreSQL transaction
 ↓
Pessimistic lock
 ↓
Check availability
 ↓
Commit
```

---

# 29. Chọn Redis nâng cao nào?

Không nên làm tất cả.

### Giữ bắt buộc

```text
1. Waiting Room
```

### Thêm

```text
2. Cache
3. Rate Limiting
4. Idempotency
```

### Optional

```text
5. Temporary Seat Hold
```

Nếu muốn project vừa sức:

> **Waiting Room + Cache + Rate Limiting + Idempotency** là combo đẹp nhất.

---

# 30. Idempotency vs Dynamic Pricing

Hai feature đều hay nhưng mục đích hoàn toàn khác.

## Idempotency

Giải quyết:

```text
duplicate request
```

Ví dụ:

```text
POST booking
POST payment
```

Nếu client retry:

```text
Không tạo booking thứ hai.
```

Đây là reliability feature.

---

# 31. Dynamic Pricing

Dynamic pricing là thay đổi giá theo:

```text
Demand
Remaining seats
Time before departure
Peak/off-peak
```

Ví dụ:

```text
Base price = 300k

> 70% seats available
→ 300k

30–70%
→ 350k

< 30%
→ 450k
```

Có thể dùng Strategy Pattern:

```text
PricingStrategy
      │
      ├── FixedPricing
      └── DynamicPricing
```

---

# 32. Dynamic Pricing có nên làm?

**Có thể làm nhưng không phải Redis feature.**

Dynamic pricing là:

```text
Business logic
+
Database
+
Pricing Strategy
```

Redis có thể cache:

```text
current demand
availability counter
```

nhưng không nên thiết kế:

```text
Redis = source of truth for price
```

### Priority

```text
Idempotency > Dynamic Pricing
```

Lý do:

- Idempotency trực tiếp giải quyết reliability của booking/payment.
- Dynamic pricing mở rộng business model nhưng phức tạp hơn.
- Dynamic pricing dễ làm project phình scope.
- Strategy Pattern có thể showcase dynamic pricing mà không cần Redis phụ trách logic chính.

---

# 33. Phase 5 — Scheduler / Cron Job

RabbitMQ **BỎ**.

Thay vào đó dùng:

```text
Spring Scheduler
```

Đây có thể xem là scheduled job, tương tự ý tưởng cron job nhưng nằm trong application.

---

# 34. Scheduler làm gì?

## 34.1. Expire pending booking

Ví dụ:

```text
Booking
PENDING
   ↓
Payment not completed
   ↓
5 minutes
   ↓
EXPIRED
```

Scheduler:

```text
Every 30 seconds
       ↓
find expired PENDING bookings
       ↓
mark EXPIRED
       ↓
release resources
```

---

# 35. Payment Expiration

Flow:

```text
Create Booking
     ↓
PENDING
     ↓
Payment window = 5 min
     ↓
Payment successful?
   ↙         ↘
 YES          NO
 ↓             ↓
CONFIRMED    EXPIRED
```

Scheduler xử lý những booking đã quá hạn.

---

# 36. Seat Hold Expiration

Nếu có temporary seat hold:

```text
Seat Hold
   ↓
TTL
   ↓
Expired
   ↓
Cleanup
```

Redis TTL có thể tự expire key.

Scheduler vẫn có thể chạy reconciliation nếu cần.

---

# 37. Trip Status Scheduler

Ví dụ:

```text
SCHEDULED
   ↓ departure time reached
BOARDING
   ↓
DEPARTED
   ↓
COMPLETED
```

Scheduler kiểm tra định kỳ.

Có thể đồng thời gửi:

```text
WebSocket notification
```

cho user.

---

# 38. Cleanup Jobs

Ví dụ:

```text
expired booking cleanup
old temporary records
old idempotency keys
old audit records
```

Không cần xóa dữ liệu business quan trọng.

---

# 39. Scheduler vs Cron

### Cron

OS-level scheduler:

```text
Linux cron
```

### Spring Scheduler

Application-level:

```java
@Scheduled(...)
```

Trong project này:

> Dùng **Spring Scheduler** là hợp lý.

Nếu deploy production nhiều instance, phải cẩn thận chuyện mỗi instance chạy job trùng nhau. Có thể dùng distributed scheduler/locking sau này nếu thực sự cần.

---

# 40. Phase 6 — PostgreSQL JSONB vs MongoDB

User đã chốt PostgreSQL.

Không nên thêm MongoDB chỉ để nói:

> "Project có SQL + NoSQL."

---

# 41. JSONB có thể dùng cho gì?

Ví dụ:

## Notification metadata

```json
{
  "delayMinutes": 45,
  "oldDeparture": "...",
  "newDeparture": "...",
  "reason": "technical"
}
```

## Passenger metadata

Nếu có các field tùy biến.

## Pricing rule configuration

Ví dụ:

```json
{
  "peakMultiplier": 1.3,
  "threshold": 0.2
}
```

## Audit metadata

```json
{
  "adminId": "...",
  "action": "CANCEL_TRIP",
  "reason": "..."
}
```

---

# 42. Tại sao JSONB phù hợp hơn MongoDB?

Nếu phần lớn domain là relational:

```text
User
Trip
Route
Seat
Booking
Payment
```

thì PostgreSQL nên là source of truth.

JSONB cho phần:

```text
semi-structured
metadata
configuration
```

trong khi vẫn giữ transaction và relational integrity.

---

# 43. Khi nào MongoDB mới đáng dùng?

Nếu project có một bounded context thực sự document-oriented.

Ví dụ:

```text
Huge activity/event log
Flexible document structure
Complex notification documents
Massive audit/event data
```

Lúc đó:

```text
PostgreSQL
= transactional core

MongoDB
= specialized document workload
```

Nhưng với project hiện tại:

> **Không cần MongoDB.**

JSONB là lựa chọn gọn hơn.

---

# 44. Phase 7 — Payment

Payment hiện tại chỉ cần mức **simple integration**.

Không xây payment engine.

Có thể dùng:

```text
Stripe Test Mode / Sandbox
```

Flow:

```text
Booking
   ↓
PENDING
   ↓
Create payment session/intent
   ↓
Stripe test environment
   ↓
success/failure
   ↓
Webhook
   ↓
Update Payment + Booking
```

Điểm quan trọng:

> Payment callback/webhook có thể bị retry → đây là một lý do rất tốt để dùng **idempotency**.

Không cần xử lý tiền thật.

---

# 45. Phase 8 — Authentication & Security

## Keycloak vs Supabase Auth

Hai cái **overlap rất lớn**.

Cả hai đều có thể đảm nhiệm:

```text
Authentication
Identity
Login
Token
JWT
User management
```

Nếu dùng Keycloak:

```text
Keycloak
    ↓
JWT
    ↓
Spring Security
    ↓
Spring Boot
```

thì **không cần Supabase Auth**.

---

# 46. Recommendation: Keycloak

Nếu mục tiêu là học backend/security architecture:

```text
Keycloak
+
Spring Security
```

rõ ràng hơn.

Supabase Auth phù hợp khi muốn auth-as-a-service và triển khai nhanh.

Keycloak phù hợp để showcase:

```text
OAuth2
OpenID Connect
JWT
Roles
Authorization
Identity Provider
```

---

# 47. Security ngoài Authentication có gì?

Có.

Security không chỉ là:

```text
Login
```

Mà nên có:

## Authorization

```text
ADMIN
CUSTOMER
```

Ví dụ:

```text
POST /admin/trips
```

chỉ ADMIN.

---

# 48. Method-level authorization

Ví dụ:

```java
@PreAuthorize("hasRole('ADMIN')")
```

hoặc permission-based rules.

---

# 49. Ownership check

Customer A không được:

```text
GET /bookings/customer-B-booking
```

Chỉ vì endpoint tồn tại.

Phải kiểm tra:

```text
booking.userId == authenticatedUserId
```

Đây là security/business authorization rất quan trọng.

---

# 50. Input Validation

Chống:

```text
invalid data
oversized input
invalid dates
invalid IDs
```

---

# 51. CORS

Chỉ allow frontend origin cần thiết.

Không:

```text
*
```

một cách tùy tiện trong production.

---

# 52. Rate Limiting

Đây vừa là:

```text
Performance
```

vừa là:

```text
Security / abuse protection
```

Redis rate limiting đặc biệt phù hợp ở đây.

---

# 53. Security Headers

Có thể cấu hình Spring Security:

```text
CSP
HSTS
X-Content-Type-Options
Frame protection
```

tùy deployment.

---

# 54. Secrets

Không commit:

```text
DB password
JWT secret
Stripe secret
Keycloak credentials
```

Dùng:

```text
Environment variables
Docker secrets / cloud secret manager
```

---

# 55. Phase 9 — WebSocket

WebSocket không thay REST.

```text
REST
 ↓
Request / Response

WebSocket
 ↓
Persistent connection
 ↓
Server can push event
```

---

# 56. WebSocket dùng cho gì?

## Live notification

Ví dụ:

```text
Admin cancels trip
       ↓
Spring Boot
       ↓
DB update
       ↓
WebSocket event
       ↓
Affected passengers
```

Thông báo:

```text
"Your trip has been cancelled."
```

## Trip delay

```text
Trip delayed 30 minutes
        ↓
WebSocket
        ↓
Passengers
```

## Booking status

```text
PENDING
 ↓
CONFIRMED
```

Frontend nhận event.

---

# 57. Chat

Nếu muốn có chat:

```text
Customer
    ↕
WebSocket
    ↕
Support/Admin
```

Nhưng chat không cần là core business.

Có thể làm:

```text
Support Chat
```

như optional feature.

---

# 58. WebSocket + DB

Nếu notification cần history:

```text
Notification
    ↓
PostgreSQL
```

Ví dụ:

```text
unread = true
```

WebSocket:

```text
real-time delivery
```

DB:

```text
persistent history
```

Hai thứ bổ sung nhau.

---

# 59. Phase 10 — Testing Strategy

Đây là phần **rất quan trọng để đưa vào CV**, vì TicketRush chưa có testing/performance showcase tương tự.

Không chọn một tool duy nhất.

Dùng mỗi tool cho đúng tầng.

---

# 60. Testing Stack — Conclusion

| Tool | Dùng để |
|---|---|
| JUnit 5 | Test framework |
| Mockito | Unit test dependency mocking |
| MockMvc | API/controller testing |
| SpringBootTest | Integration testing |
| Testcontainers | PostgreSQL/Redis thật |
| k6 | Load/performance testing |
| JMeter | Optional performance experiments |
| WebSocket test | Realtime behavior |

### Priority

```text
JUnit + Mockito
        ↓
MockMvc
        ↓
Testcontainers
        ↓
Concurrency test
        ↓
k6
        ↓
JMeter (optional)
```

---

# 61. JUnit

Test:

```text
BookingService
PricingService
SeatService
TripService
```

Cases:

```text
valid booking
invalid booking
seat unavailable
booking cancellation
pricing
expiration
authorization rules
```

---

# 62. Mockito

Mock dependency:

```text
BookingService
   ↓
mock SeatRepository
mock BookingRepository
mock PaymentService
```

Không cần PostgreSQL.

Mục tiêu:

> Test business logic isolation.

---

# 63. MockMvc

Test HTTP layer.

Ví dụ:

```http
POST /api/bookings
```

Test:

```text
HTTP 201
HTTP 400
HTTP 401
HTTP 403
HTTP 404
```

và JSON response.

---

# 64. Testcontainers

Đây là phần rất đáng thêm.

Thay vì:

```text
Mock PostgreSQL
```

dùng:

```text
JUnit
 ↓
Testcontainers
 ↓
Real PostgreSQL
 ↓
Real JPA/Hibernate
```

Test:

```text
transaction
constraint
locking
repository
SQL
```

Có thể chạy Redis container để test Redis integration.

---

# 65. Concurrency Test

Đây là test **rất đáng đưa vào CV**.

Scenario:

```text
10 / 50 / 100 concurrent requests
           ↓
same trip
same seat
```

Expected:

```text
1 successful booking
N - 1 rejected
```

Không:

```text
N successful bookings
```

Test này chứng minh locking không chỉ nằm trên code mà thực sự bảo vệ business invariant.

---

# 66. k6

k6 không phải unit test.

Nó là:

> **Load / performance testing tool.**

Ví dụ:

```text
100 virtual users
       ↓
search trip
       ↓
view seats
       ↓
booking
```

Đo:

```text
Throughput
Latency
p50
p95
p99
Error rate
Requests/sec
```

---

# 67. k6 Benchmark — Phần ăn điểm

Đừng chỉ chạy:

```text
100 users
```

rồi screenshot.

Hãy benchmark trước/sau optimization.

## Benchmark #1 — Index

```text
Version A
No composite index
       ↓
k6
       ↓
p95 / throughput

Version B
Composite index
       ↓
k6
       ↓
p95 / throughput
```

Report:

```text
Before
p95 = X ms

After
p95 = Y ms

Improvement = Z%
```

---

# 68. Benchmark #2 — Redis Cache

```text
Cache OFF
   ↓
k6

Cache ON
   ↓
k6
```

Compare:

```text
Latency
Throughput
DB query load
```

---

# 69. Benchmark #3 — Concurrency

```text
10 users
50 users
100 users
500 users
```

Measure:

```text
error rate
p95
p99
throughput
```

Có thể tạo chart:

```text
Users
  │
  │          /
  │        /
  │      /
  │____/____________
        Latency
```

---

# 70. JMeter

JMeter có thể làm những test tương tự k6.

Không cần duplicate toàn bộ test suite.

### Recommendation

**k6 = primary performance tool**

**JMeter = optional secondary tool**

JMeter có lợi nếu muốn:

- GUI test plan
- Thread Group
- CSV test data
- Assertions
- Demo performance testing

Nếu thời gian hạn chế:

> bỏ JMeter trước, giữ k6.

---

# 71. Phase 11 — Performance Optimization

Sau khi functional test pass:

```text
Correctness
   ↓
Benchmark
   ↓
Profile
   ↓
Optimize
   ↓
Benchmark again
```

---

# 72. Performance checklist

## Database

```text
Index
Composite Index
EXPLAIN ANALYZE
Pagination
N+1
JOIN strategy
Projection
```

## Connection Pool

```text
HikariCP
```

Không tự mở/đóng JDBC connection trong Service.

Spring/Hibernate/Hikari quản lý lifecycle.

---

# 73. Redis

Benchmark:

```text
DB only
vs
Redis cache
```

Kiểm tra:

```text
cache hit ratio
latency
DB load
```

---

# 74. API

Kiểm tra:

```text
response size
pagination
unnecessary joins
serialization
```

---

# 75. Phase 12 — Observability / Benchmark Report

Nên có một report:

```text
Performance Report
```

Gồm:

```text
Test scenario
Hardware/environment
Number of virtual users
Duration
p50
p95
p99
Throughput
Error rate
```

---

# 76. Suggested k6 Scenarios

## Scenario A — Normal browsing

```text
100 VUs
Search trips
View trip
View seats
```

## Scenario B — Booking load

```text
100 VUs
Search
Select
Book
```

## Scenario C — Hot trip

```text
500 VUs
Same trip
Different seats
```

## Scenario D — Hot seat

```text
100 VUs
Same trip
Same seat
```

Scenario D cực kỳ quan trọng để chứng minh concurrency.

---

# 77. Phase 13 — Docker / Deployment

Docker Compose:

```text
docker-compose
      │
 ┌────┼───────────────┐
 ↓    ↓               ↓
API PostgreSQL      Redis
      │
      └──── Keycloak
```

Frontend có thể chạy riêng.

---

# 78. Production-like Environment

Không nhất thiết phải có Kubernetes.

Có thể:

```text
Docker
+
PostgreSQL
+
Redis
+
Keycloak
```

đủ để demonstrate architecture.

---

# 79. Final Feature Matrix

| Feature | Priority | Công nghệ |
|---|---:|---|
| CRUD | P0 | Spring Boot/JPA |
| Pagination | P0 | Spring Data |
| Validation | P0 | Bean Validation |
| SQL constraints | P0 | PostgreSQL |
| Transaction | P0 | Spring/JPA |
| Seat concurrency | P0 | PostgreSQL Pessimistic Lock |
| Optimistic locking | P1 | `@Version` |
| Indexing | P1 | PostgreSQL |
| EXPLAIN ANALYZE | P1 | PostgreSQL |
| N+1 optimization | P1 | Hibernate |
| Waiting Room | P1 | Redis ZSET |
| Cache | P1 | Redis |
| Rate limiting | P1 | Redis |
| Idempotency | P1 | Redis |
| Temporary seat hold | P2 | Redis TTL |
| Scheduler | P1 | Spring `@Scheduled` |
| Booking expiration | P1 | Scheduler |
| Payment expiration | P1 | Scheduler |
| Keycloak | P1 | Keycloak |
| Authorization | P1 | Spring Security |
| WebSocket notification | P2 | WebSocket |
| Chat | P2 | WebSocket |
| JSONB | P2 | PostgreSQL |
| MongoDB | P3 / Not needed | — |
| Stripe test mode | P2 | Stripe |
| JUnit | P0 | JUnit 5 |
| Mockito | P0 | Mockito |
| MockMvc | P1 | Spring |
| Testcontainers | P1 | Testcontainers |
| Concurrency test | P1 | JUnit |
| k6 | P1 | k6 |
| JMeter | P2 | JMeter |
| RabbitMQ | **BỎ** | — |

---

# 80. Phase Dependency

```text
PHASE 1
Database
   ↓
PHASE 2
CRUD + REST API
   ↓
PHASE 3
Booking Business Logic
   ↓
PHASE 4
Concurrency + Locking
   ↓
PHASE 5
Redis
   ↓
PHASE 6
Scheduler
   ↓
PHASE 7
Security / Keycloak
   ↓
PHASE 8
Testing
   ↓
PHASE 9
Performance / k6
   ↓
PHASE 10
WebSocket / Optional features
```

Security có thể được scaffold sớm để bảo vệ API, nhưng **về learning order**, đi từ DB → API → security là hợp lý.

---

# 81. Recommended Implementation Order

## Sprint 1

```text
Project setup
PostgreSQL
Entity
Migration
Repository
```

## Sprint 2

```text
CRUD
DTO
Validation
Exception handling
Pagination
Filtering
```

## Sprint 3

```text
Trip search
Seat management
Booking
Cancellation
```

## Sprint 4

```text
Transaction
Pessimistic locking
DB constraints
Concurrency tests
```

## Sprint 5

```text
Indexes
EXPLAIN ANALYZE
N+1
Query optimization
```

## Sprint 6

```text
Redis Waiting Room
Cache
Rate limiting
```

## Sprint 7

```text
Idempotency
Temporary seat hold (optional)
Scheduler
Expiration
```

## Sprint 8

```text
Keycloak
Spring Security
RBAC
Ownership authorization
```

## Sprint 9

```text
JUnit
Mockito
MockMvc
Testcontainers
```

## Sprint 10

```text
k6
Load tests
Concurrency load
Benchmark
```

## Sprint 11

```text
WebSocket
Notification
Optional chat
```

## Sprint 12

```text
Stripe test mode
Docker
Documentation
Performance report
CV
```

---

# 82. What NOT To Build

Đã chốt:

## ❌ RabbitMQ

Không cần.

## ❌ Kafka

Không cần.

## ❌ Microservices

Không cần.

## ❌ MongoDB

Không cần nếu JSONB giải quyết được use case.

## ❌ Redis distributed lock

Không dùng làm core concurrency mechanism.

## ❌ Payment engine

Không xây.

## ❌ Kubernetes

Không cần.

## ❌ Elasticsearch

Không cần.

## ❌ CQRS/Event Sourcing

Không cần.

Mục tiêu là:

> **Một monolith nhưng engineering quality cao.**

---

# 83. CV Positioning

Không nên ghi:

> "Built a railway booking CRUD application."

Nên nhấn mạnh:

```text
Built a Spring Boot modular monolith for railway and bus
booking with PostgreSQL transaction management, database
index optimization, pessimistic/optimistic concurrency control,
Redis-based virtual waiting room, caching, rate limiting and
idempotent booking operations.
```

Testing:

```text
Implemented unit, integration and concurrency testing using
JUnit, Mockito, MockMvc and Testcontainers, and performed
load/performance benchmarking with k6.
```

Performance:

```text
Benchmarked API performance under concurrent booking traffic
and compared database query performance before/after indexing
using EXPLAIN ANALYZE and k6.
```

---

# 84. Final Architecture

```text
                              CLIENT
                                │
                    ┌───────────┴───────────┐
                    ↓                       ↓
                  REST                  WebSocket
                    │                       │
                    ↓                       ↓
             Spring Boot API          Live Events
                    │
          ┌─────────┴─────────┐
          ↓                   ↓
      Security             Controller
          │                   │
      Keycloak                ↓
          │                Service
          │                   │
          │          ┌────────┼─────────┐
          │          ↓        ↓         ↓
          │       Booking   Pricing   Notification
          │          │
          │          ↓
          │      Repository
          │          │
          │          ↓
          │     PostgreSQL
          │          │
          │   ┌──────┼─────────────┐
          │   ↓      ↓             ↓
          │ Index  Transaction   Constraints
          │        + Locking
          │
          └─────────────────────────────────────┐
                                                │
                           ┌────────────────────┴──────┐
                           ↓                           ↓
                        Redis                     Scheduler
                           │                           │
             ┌─────────────┼────────────┐       ┌────┼────┐
             ↓             ↓            ↓       ↓    ↓    ↓
        Waiting Room     Cache      Rate Limit Expire Trip Cleanup
             │                          │       Booking Status
             │                          │       Payment
             ↓                          ↓
        Active Users                Idempotency
                                        │
                                        ↓
                                   Temporary State

                         PostgreSQL = SOURCE OF TRUTH
                         Redis = FAST / TEMPORARY STATE
```

---

# 85. Final Decision — Chốt

## Database

**PostgreSQL**

## Architecture

**Modular Monolith**

## CRUD

**Advanced CRUD + pagination/filtering + DTO + validation + exception handling**

## SQL

**Index + composite index + EXPLAIN ANALYZE + transaction + constraints + N+1 optimization**

## Multi-schema

**Không cần ban đầu; chỉ dùng nếu domain boundary lớn lên**

## Concurrency

**Pessimistic locking cho seat booking**

**Optimistic locking cho resource phù hợp**

**DB constraint làm safety net**

## Redis

**Giữ Virtual Waiting Room**

Thêm:

**Cache + Rate Limiting + Idempotency**

Optional:

**Temporary Seat Hold**

## RabbitMQ

**BỎ**

## Scheduler

**Spring `@Scheduled`**

Dùng cho:

**booking/payment expiration + trip status + cleanup**

## NoSQL

**Ưu tiên PostgreSQL JSONB**

**Không cần MongoDB**

## Payment

**Stripe test/sandbox — đơn giản, để sau core**

## Auth

**Keycloak + Spring Security**

**Không cần Supabase Auth**

## Realtime

**WebSocket cho notification; chat là optional**

## Testing

**JUnit + Mockito + MockMvc + Testcontainers + concurrency test + k6**

**JMeter optional**

## Performance

**k6 benchmark là feature quan trọng**

Đặc biệt:

```text
Before Index
      vs
After Index

Cache OFF
      vs
Cache ON

Low concurrency
      vs
High concurrency

Normal trip
      vs
Hot trip / hot seat
```

---

# 86. One-line Project Definition

> **A modular monolith railway and bus booking system focused on reliable booking under concurrency, advanced PostgreSQL optimization, Redis-based traffic control and idempotency, scheduled expiration, secure authentication/authorization, and measurable automated load/performance testing.**
