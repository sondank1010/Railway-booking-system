# Outline triển khai authentication và authorization

## 1. Hướng triển khai đề xuất

**Supabase Auth quản lý tài khoản đăng nhập và cấp token; Spring Boot là OAuth2 Resource Server, xác thực JWT và phân quyền nghiệp vụ bằng PostgreSQL.**

**Ràng buộc đã chốt:** frontend chỉ gọi Spring, không gọi Supabase SDK/Auth/Data API trực tiếp. Spring cung cấp toàn bộ API auth và gọi Supabase như IdP qua HTTP. Supabase vẫn kiểm tra password, cấp/refresh token; Spring điều phối luồng và quản lý hồ sơ nghiệp vụ.

| Thành phần | Trách nhiệm |
| --- | --- |
| Supabase Auth | Đăng ký, đăng nhập, xác minh email, reset password, refresh session, ký access token |
| Frontend | Gọi API register/login/refresh/logout của Spring, gửi access token đến API nghiệp vụ |
| Spring AuthController/AuthService | Nhận request auth, gọi Supabase qua SupabaseAuthClient, chuẩn hóa response/lỗi |
| Spring Security Resource Server | Kiểm tra chữ ký và claims của access token |
| Backend + `app_user` | Hồ sơ nghiệp vụ, role, trạng thái tài khoản, quyền sở hữu booking/payment/ticket |

Phân biệt các lựa chọn:

- **Tự viết JWT filter:** không cần. Spring đã có `BearerTokenAuthenticationFilter` và `JwtDecoder`; phần tự viết nên tập trung vào ánh xạ người dùng và phân quyền.
- **OAuth2 Resource Server:** chọn hướng này. Tên có OAuth2 nhưng backend vẫn là REST monolith nhận Bearer JWT, không phải một hệ thống microservices.
- **Spring Authorization Server:** dùng khi tự vận hành bên cấp token. Không cần thêm vì Supabase đã đảm nhiệm phần đó.
- **OAuth2 Client / `oauth2Login()`:** không cần cho luồng email/password qua HTTP tới Supabase. Social login sau này cần thiết kế riêng luồng redirect/callback qua Spring.

Cơ chế JWT và các điểm mở rộng của Spring được mô tả trong [Spring Security 6.5 Resource Server](https://docs.spring.io/spring-security/reference/6.5/servlet/oauth2/resource-server/jwt.html).

## 2. Điểm xuất phát trong repository

- Backend dùng Java 21, Spring Boot `3.5.16`, Maven; đã thêm Security starter, OAuth2 Resource Server starter và `spring-security-test`.
- Đã có `SecurityConfig`: stateless, tắt form login/HTTP Basic/logout, bật JWT mặc định; mở Swagger, yêu cầu xác thực cho `GET /api/v1/auth/check`, còn lại `denyAll()`.
- `application-dev.yaml` đã có issuer, JWKS, audience `authenticated` và ES256. Chưa xác nhận biến môi trường trong tiến trình chạy hoặc kết quả kiểm tra bằng token thật.
- Theo ảnh dashboard đã kiểm tra, current signing key là ECC (P-256), tương ứng ES256. Không cần tạo/rotate key cho bước tích hợp này.
- Chưa có controller cho `/api/v1/auth/check`; khai báo matcher không tự tạo endpoint.
- `AppUser` đã có UUID nội bộ, `externalSubject`, email, role `USER/ADMIN`, status `ACTIVE/LOCKED/INACTIVE`.
- `externalSubject` đã được khai báo unique ở entity; cần kiểm tra constraint thực tế trong PostgreSQL trước khi viết migration bổ sung.
- Booking, ticket và một số thao tác payment đang nhận `X-User-Id`.
- `GET /api/v1/bookings/{bookingId}/payments` và `GET /api/v1/payments/{id}` hiện chưa truyền actor từ controller vào service: phải bổ sung kiểm tra ownership.
- API CRUD `app-users` hiện có thể tạo hồ sơ và sửa status; cần tách khỏi API tự quản lý hồ sơ của người dùng.

Giữ `app_user.id` làm khóa nội bộ để không phải thay foreign key của booking. Ánh xạ:

```text
JWT đã được xác thực: sub
          ↓
app_user.external_subject
          ↓
app_user.id → booking.user_id
```

Không dùng email làm khóa liên kết tài khoản.

`auth.users` do Supabase quản lý tài khoản đăng nhập; `public.app_user` là hồ sơ nghiệp vụ của ứng dụng. Tạo user ở một bên không tự tạo user ở bên kia nếu chưa có luồng đồng bộ. Không cần `UserDetailsService`, `PasswordEncoder`, `JwtEncoder` hay service tự phát JWT trong backend cho hướng này.

## 3. Bước 1 — Thêm dependency

Trong `project-backend/pom.xml`:

```xml
<!-- Security nền tảng; khai báo trực tiếp để thể hiện chủ đích -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>

<!-- Bearer JWT / Resource Server; kéo theo hỗ trợ JOSE -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-test</artifactId>
    <scope>test</scope>
</dependency>
```

Để Spring Boot quản lý version. Resource Server starter đã kéo theo Security starter, nên có thể bỏ khai báo Security starter riêng nếu muốn dependency tối thiểu.

Không cần thêm `jjwt`, Auth0 JWT, Supabase Java SDK hay Authorization Server starter cho luồng này. Backend xác minh JWT bằng public key, không cần gọi Supabase cho từng request.

## 4. Bước 2 — Chuẩn bị Supabase Auth

1. Tạo/chọn project riêng cho môi trường development.
2. Bật email/password và quyết định yêu cầu xác minh email; đề xuất bật trước khi mở cho người dùng thật.
3. Cấu hình Site URL và redirect allowlist cho callback, xác minh email, reset password; tách localhost và production.
4. Kiểm tra signing key đang hoạt động. Đề xuất dùng asymmetric key **ES256**, rồi cấu hình backend đúng thuật toán thực tế.
5. Lấy project URL và publishable key cho SupabaseAuthClient phía Spring để gọi các API auth thông thường. Secret key hoặc legacy `service_role` chỉ dành cho tác vụ quản trị cần đặc quyền; không đưa vào frontend.
6. Tạo tài khoản thử nghiệm và kiểm tra access token: `iss`, `aud`, `sub`, `exp`, `alg`, `kid`. Không log toàn bộ token.

JWKS cho project hosted thông thường nằm tại:

```text
https://<project-ref>.supabase.co/auth/v1/.well-known/jwks.json
```

Nếu project còn dùng legacy HS256, JWKS không cung cấp shared secret để xác minh theo cách trên. Chuyển sang asymmetric signing key theo quy trình Supabase; xem xét token cũ và thời gian chuyển tiếp trước khi tắt key cũ. Không tự mở rộng danh sách thuật toán chấp nhận theo header của token. Tham khảo [JWT signing keys](https://supabase.com/docs/guides/auth/signing-keys) và [JWT của Supabase](https://supabase.com/docs/guides/auth/jwts).

## 5. Bước 3 — Cấu hình xác thực backend

Ví dụ cấu hình dự kiến cho project sử dụng ES256:

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${SUPABASE_URL}/auth/v1
          jwk-set-uri: ${SUPABASE_URL}/auth/v1/.well-known/jwks.json
          audiences:
            - authenticated
          jws-algorithms:
            - ES256
```

`SUPABASE_URL` không có dấu `/` cuối. Xác nhận issuer và audience từ project thực tế; nếu dùng custom domain phải cập nhật chính xác. Khai báo JWKS trực tiếp để không phụ thuộc vào discovery endpoint.

Đặt `SUPABASE_URL=https://<project-ref>.supabase.co` trong Environment variables của cấu hình chạy IntelliJ. Đây là Project URL, không phải URL dashboard, URL JDBC hay ID của signing key. Gộp YAML vào block `spring:` hiện có.

Nguồn của cách nối URL: [Supabase JWT — Verifying a JWT from Supabase](https://supabase.com/docs/guides/auth/jwts#verifying-a-jwt-from-supabase) công bố endpoint `/auth/v1/.well-known/jwks.json`; [Spring Security — JWK Set URI](https://docs.spring.io/spring-security/reference/6.5/servlet/oauth2/resource-server/jwt.html#oauth2resourceserver-jwt-jwkseturi) hướng dẫn cấu hình issuer và JWKS.

Các việc trong `SecurityConfig`:

- Tạo `SecurityFilterChain`, bật `.oauth2ResourceServer(...jwt...)`.
- Dùng `SessionCreationPolicy.STATELESS`; tắt form login và HTTP Basic.
- Chỉ tắt CSRF khi Spring API nhận token qua `Authorization` header và không xác thực bằng cookie tự gửi của trình duyệt. Nếu đổi sang cookie auth tại Spring, phải thiết kế CSRF tương ứng.
- CORS allowlist đúng origin frontend, cho phép header `Authorization`, `Content-Type` và preflight. Không coi CORS là cơ chế phân quyền.
- Public chỉ những endpoint đọc được liệt kê cụ thể theo HTTP method; phần còn lại yêu cầu quyền phù hợp hoặc từ chối mặc định.
- Bật method security nếu dùng `@PreAuthorize`.
- Viết `AuthenticationEntryPoint` trả JSON `401`, `AccessDeniedHandler` trả JSON `403`, thống nhất format lỗi hiện có. Lỗi tại security filter không tự đi qua controller advice.

JWT phải được kiểm tra chữ ký, thuật toán, issuer, audience, thời hạn và `sub` hợp lệ trước khi truy cập dữ liệu nghiệp vụ. Nếu tự khai báo `JwtDecoder`, phải giữ đầy đủ các validator; không giả định YAML vẫn tự áp dụng vào bean tùy chỉnh.

### Mốc tiếp theo — Kiểm tra JWT thật trước khi nối AppUser

1. Viết `AuthCheckController` với `GET /api/v1/auth/check`, nhận `@AuthenticationPrincipal Jwt jwt`, trả DTO hoặc map chứa `subject = jwt.getSubject()`. Endpoint tạm này chỉ kiểm tra danh tính JWT, chưa kiểm tra hồ sơ/role trong database.
2. Tạo tài khoản thử nghiệm tại Supabase Authentication → Users → Add user; đảm bảo tài khoản đã xác minh email trước khi đăng nhập.
3. Viết `POST /api/v1/auth/login` tại Spring theo mục 5a bên dưới; trong Postman gọi endpoint Spring này với JSON gồm `email` và `password`.
4. Spring gọi Supabase `/auth/v1/token?grant_type=password` với header `apikey: <publishable key>`, `Content-Type: application/json`. Frontend/Postman dùng API của ứng dụng không cần biết API key Supabase.
5. Lấy `access_token` trong response, gọi `GET http://localhost:8080/api/v1/auth/check` với `Authorization: Bearer <access_token>`.
6. Xác nhận token hợp lệ trả `200` và subject trùng UID Supabase; bỏ token hoặc gửi token không hợp lệ trả `401`. Không chỉ dựa vào việc ứng dụng khởi động thành công.

Giữ `.anyRequest().denyAll()` trong giai đoạn này. Chưa mở toàn bộ CRUD chỉ bằng `.authenticated()` khi chưa có kiểm tra ADMIN và ownership. Swagger public chỉ dành cho dev theo chính sách môi trường.

`jwt(Customizer.withDefaults())` dùng ánh xạ scope mặc định; không tự đọc role từ `app_user`. Chưa copy converter đọc claim `roles` của POC cũ. Thêm matcher cho các endpoint auth thực tế của Spring theo mục 5a; không copy đường dẫn của project khác.

Sau khi mốc này đạt, chuyển sang mục 6: `CurrentUserService`, `GET /api/v1/me`, onboarding; bỏ endpoint kiểm tra tạm khi đã có endpoint hồ sơ phù hợp.

## 5a. API auth của Spring — Supabase chỉ là IdP

Thứ tự triển khai: properties/HTTP client → DTO → login service/controller → kiểm tra JWT thật → register và hồ sơ → refresh/logout → recovery.

| Endpoint Spring dự kiến | HTTP call tới Supabase | Quyền tại Spring |
| --- | --- | --- |
| POST `/api/v1/auth/login` | POST `/auth/v1/token?grant_type=password` | permitAll |
| POST `/api/v1/auth/register` | POST `/auth/v1/signup` | permitAll |
| POST `/api/v1/auth/refresh` | POST `/auth/v1/token?grant_type=refresh_token` | permitAll; refresh token được IdP xác thực |
| POST `/api/v1/auth/logout` | POST `/auth/v1/logout` với access token người dùng và scope được chọn rõ ràng | authenticated |
| POST `/api/v1/auth/forgot-password` | POST `/auth/v1/recover` | permitAll; response chung tránh lộ email tồn tại |
| POST `/api/v1/auth/reset-password` | POST `/auth/v1/verify` type recovery, rồi PUT `/auth/v1/user` với recovery access token | permitAll cho luồng OTP; phải verify trước khi đổi password |

- `SupabaseAuthProperties`: URL và API key đọc từ env; giữ riêng cấu hình này với cấu hình Resource Server JWT.
- `SupabaseAuthClient`: dùng HTTP client được inject (ví dụ RestClient), timeout rõ ràng, typed request/response DTO; không dùng raw Map và không log password/token.
- `AuthService`: điều phối login/register/refresh/logout, chuẩn hóa lỗi; không tự ký JWT hoặc lưu password.
- `AuthController`: validate request, gọi service, trả contract của ứng dụng. Login/refresh response gồm accessToken, refreshToken, tokenType, expiresIn; không cache response chứa token.
- Header `apikey` là API key của ứng dụng; `Authorization: Bearer ...` cho logout/update user là JWT của người dùng. Không copy `setBearerAuth(apiKey)` từ POC cho mọi request: publishable key không phải JWT.
- Chỉ mở đúng HTTP method POST của login/register/refresh/recovery. Refresh không yêu cầu access token còn hạn; client không gắn access token đã hết hạn vào request refresh.
- Không tự retry mù quáng signup hoặc refresh sau timeout; IdP có thể đã xử lý request và refresh token có thể đã được rotate.
- Phân biệt credentials sai (`401`), rate limit (`429`) và IdP lỗi/timeout (`502/503/504` theo contract); không trả nguyên lỗi nội bộ của IdP.
- Public register chỉ tạo USER. Không có public registerAdmin; role/status quản lý tại database, không tin role trong signup metadata.
- Khi bật email confirmation, signup có thể chưa trả session. Response phải biểu diễn trạng thái chờ xác minh; callback/OTP xác minh cũng đi qua Spring, không yêu cầu frontend gọi SDK Supabase.
- HTTP call Supabase và transaction PostgreSQL không cùng một transaction. Không giả định `@Transactional` rollback được signup tại IdP. Trước mắt giữ onboarding sau xác thực (mục 6), hỗ trợ retry idempotent nếu thiếu hồ sơ; không tự link user theo email hoặc signup response chưa xác thực.

Tham khảo [Supabase Auth HTTP API](https://github.com/supabase/auth) và [phân biệt API key với user token](https://supabase.com/docs/guides/api/api-keys).

## 6. Bước 4 — Liên kết Supabase user với AppUser

Đề xuất dùng onboarding rõ ràng, không tự insert user trong JWT filter:

1. Người dùng gọi Spring login; Spring đăng nhập qua Supabase thành công.
2. Frontend gọi `GET /api/v1/me` bằng Bearer token.
3. Backend tìm `AppUser` theo `sub`; nếu chưa có hồ sơ, trả lỗi nghiệp vụ `PROFILE_NOT_FOUND` để frontend mở form onboarding.
4. Frontend gọi endpoint mới `POST /api/v1/me/profile`, chỉ gửi tên và thông tin hồ sơ được phép.
5. Backend lấy `externalSubject` từ JWT đã xác thực, gán `USER`, `ACTIVE`; email lấy từ danh tính đã xác thực theo chính sách email/password, không lấy từ body để chứng minh danh tính.
6. Tạo hồ sơ trong transaction rồi trả DTO. Các request sau dùng UUID nội bộ.

Các quy tắc cần chốt khi implement:

- `firstName`, `lastName`, email hiện bắt buộc: onboarding phải đáp ứng constraint; nếu thêm phone-only login sau này phải điều chỉnh model trước.
- Endpoint onboarding phải dùng được với JWT hợp lệ nhưng chưa có `AppUser`; các API nghiệp vụ thì yêu cầu hồ sơ `ACTIVE`.
- UNIQUE constraint trên `external_subject` là chốt chống tạo trùng khi hai request onboarding chạy đồng thời. Dùng upsert hoặc xử lý conflict rồi đọc lại trong transaction mới; không tiếp tục query trong transaction đã bị lỗi constraint.
- Nếu email trùng với hồ sơ cũ chưa liên kết, trả conflict và xử lý liên kết bằng quy trình riêng đã xác minh. Không tự gắn tài khoản theo email.
- Không cho người dùng tự sửa `externalSubject`, role, status. Cấp ADMIN ban đầu qua thao tác quản trị được kiểm soát.
- Không tự ghi đè hồ sơ từ metadata ở mỗi request. Thay đổi email đăng nhập đi qua Supabase và có quy trình đồng bộ rõ ràng.

Đề xuất `CurrentUserService` resolve một lần trong mỗi request nghiệp vụ, trả actor gồm `appUserId`, role và status. Dùng actor cho cả kiểm tra role lẫn ownership; tránh mỗi lớp lại query cùng một user.

Role nghiệp vụ lấy từ database, không lấy từ `user_metadata`. Claim `role=authenticated` của Supabase không tương đương `ROLE_USER` hoặc `ROLE_ADMIN` của ứng dụng.

Có thể dùng một authorization bean đọc actor cho `@PreAuthorize`. Nếu chọn `hasRole(...)` thì cần ánh xạ role database sang `GrantedAuthority`; JWT mặc định không tự tạo các authority này. Không bắt buộc profile tồn tại ngay ở converter chung vì sẽ chặn onboarding.

## 7. Bước 5 — Thay mock identity và áp quyền

Xóa việc dùng `X-User-Id` làm nguồn danh tính ở controller/service boundary. Actor lấy từ JWT đã xác thực và ánh xạ `AppUser`; header cũ không được làm phương án dự phòng.

Ma trận quyền đề xuất:

| Nhóm API | Quyền |
| --- | --- |
| GET tra cứu ga, tuyến, chuyến, giá và ghế phục vụ tìm kiếm | Public theo allowlist endpoint cụ thể |
| POST/PATCH/DELETE dữ liệu ga, tuyến, xe, chuyến, mẫu ghế | ADMIN và ACTIVE |
| `/api/v1/me`, cập nhật hồ sơ cá nhân | Chính người dùng; chỉ các field cho phép |
| Tạo booking, danh sách booking/ticket của tôi | USER hoặc ADMIN có hồ sơ ACTIVE |
| Đọc/hủy booking, đọc ticket, tạo/đọc/hủy payment | Chủ sở hữu và ACTIVE |
| CRUD `/api/v1/app-users/**` hiện có | ADMIN; không dùng làm API đăng ký |
| `mock-success` payment | Chỉ môi trường dev/test, có kiểm tra chủ sở hữu; không expose trong production |
| Swagger, Actuator | Chính sách riêng theo môi trường; chỉ public health tối thiểu nếu cần |

ADMIN không tự động được quyền thao tác booking của người khác. Nếu cần hỗ trợ khách hàng, bổ sung use case và quyền riêng có chủ đích.

Ownership kiểm tra trong service/repository: payment → booking → user, ticket → booking → user. Nên query theo cả resource ID và owner ID khi phù hợp. Với resource không thuộc người gọi, thống nhất trả `404` để hạn chế lộ sự tồn tại; thiếu role hoặc tài khoản bị khóa trả `403`.

Đặc biệt bổ sung actor vào hai API đọc payment đang thiếu ở mục 2. UUID khó đoán không thay thế kiểm tra ownership.

Kiểm tra `ACTIVE` ở mọi API nghiệp vụ được bảo vệ để việc khóa tài khoản trong database có hiệu lực ở request kế tiếp. Chưa cache role/status trong giai đoạn đầu.

## 8. Bước 6 — Tích hợp frontend và session

Luồng mục tiêu:

```text
Frontend → Spring AuthController → AuthService → SupabaseAuthClient: đăng nhập
Supabase Auth → Spring → Frontend: access token + refresh token
Frontend → Spring API: Authorization: Bearer <access_token>
Spring Security → xác thực JWT bằng JWKS
Backend → tìm AppUser → kiểm tra status/role/ownership → xử lý nghiệp vụ
```

- Frontend không dùng Supabase SDK; mọi thao tác signup/login/logout/refresh/reset password gọi Spring.
- Baseline API trả token bằng JSON, API nghiệp vụ nhận Bearer header. Phải chốt cách lưu refresh token phía client trước khi triển khai frontend. Nếu chuyển refresh token sang HttpOnly cookie, thiết kế CSRF/origin checks cho các endpoint dùng cookie; không giữ tắt CSRF toàn cục mà không đánh giá lại.
- Khi frontend hoặc Next server gọi Spring, gửi **access token của người dùng**, không gửi publishable key hay refresh token làm Bearer token.
- Client điều phối một refresh request tại một thời điểm qua Spring và thay cả access/refresh token bằng kết quả mới. Khi gặp `401` do hết hạn, refresh rồi retry có giới hạn. Không tự retry vô hạn hay tự phát lại thao tác ghi có nguy cơ tạo trùng; booking/payment cần chính sách idempotency riêng.
- Redirect hoặc middleware frontend chỉ hỗ trợ UX. Spring vẫn phải xác thực mọi request.
- Refresh token thuộc luồng Supabase session; không cần lưu thêm vào database booking.

Logout kết thúc session theo scope được chọn, nhưng access token đã phát có thể còn hợp lệ đến khi hết hạn. Không hứa “logout là mọi JWT bị vô hiệu ngay”. Giai đoạn đầu chấp nhận giới hạn này, chọn TTL phù hợp và dùng status database để khóa tài khoản. Chỉ thiết kế kiểm tra session/revocation bổ sung khi có yêu cầu thu hồi ngay từng session. Xem [Supabase sign out](https://supabase.com/docs/guides/auth/signout).

## 9. Bước 7 — Kiểm thử và tiêu chí hoàn thành

- Thiếu/sai/hết hạn token → `401`; sai issuer, audience, chữ ký, thuật toán hoặc thiếu subject hợp lệ → bị từ chối.
- Token hợp lệ nhưng `LOCKED/INACTIVE` → `403`; USER gọi API quản trị → `403`.
- User A không đọc/hủy booking, ticket, payment của B; thử cả endpoint đọc payment hiện đang thiếu actor.
- Gửi `X-User-Id` của B cùng token A không thay đổi actor.
- Onboarding lặp lại/đồng thời không tạo hai user; email collision không gây tự liên kết tài khoản.
- Gửi role/status/subject trong body hoặc metadata không nâng quyền.
- CORS/preflight từ frontend hoạt động; endpoint ngoài allowlist không vô tình public.
- Mock payment success không tồn tại hoặc bị chặn trong production.
- Test authorization bằng `spring-security-test`; bổ sung test decoder với JWT ký bằng test key và JWKS local. `jwt()` mock không kiểm tra chữ ký thật.
- Smoke test với Supabase dev: đăng ký → xác minh email → đăng nhập → onboarding → đặt vé → xem vé của tôi → refresh → logout.

Không đặt token/key thật vào source, fixture hoặc log. Khi triển khai, cập nhật API specification và OpenAPI sang Bearer authentication, bỏ hướng dẫn `X-User-Id`.

## 10. Thứ tự chia công việc

1. **Dependency + Supabase dev + JWT config + Spring login API:** lấy token qua Spring, xác thực được token thật và trả đúng `401`.
2. **Identity + onboarding:** resolve `sub → AppUser`, kiểm tra status, hoàn tất hồ sơ.
3. **Authorization:** áp role, thay toàn bộ `X-User-Id`, kiểm tra ownership và bảo vệ admin CRUD.
4. **Auth API và frontend:** hoàn thiện register/refresh/logout/recovery qua Spring, nối session/onboarding với backend.
5. **Tests + tài liệu:** kiểm thử token thật và phân quyền, cập nhật API contract.

Các thành phần dự kiến: `SecurityConfig`, security error handlers, `SupabaseAuthProperties`, `SupabaseAuthClient`, `AuthService`, `AuthController`, auth DTO, `CurrentUserService`, authorization bean, `MeController`, profile DTO và service onboarding. Giữ xử lý nghiệp vụ ở service, không thêm Redis, message broker hay hệ thống cấp JWT thứ hai.

Tài liệu này là outline và ghi nhận tiến độ cấu hình, không phải xác nhận tích hợp đã chạy thành công. Cần hoàn thành kiểm tra token thật, liên kết hồ sơ và phân quyền trước khi coi auth hoàn tất.
