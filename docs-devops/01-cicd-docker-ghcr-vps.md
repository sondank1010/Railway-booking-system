# Project 1 — CI/CD với Docker, GHCR và VPS

## 1. Mục tiêu

Xây dựng quy trình từ commit đến triển khai Spring Boot backend lên VPS: kiểm thử, kiểm tra bảo mật, đóng gói image, lưu trên GitHub Container Registry (GHCR), deploy, kiểm tra sức khỏe và rollback. Mục tiêu học là vận hành phần mềm và tự động hóa phát hành; không cần phát triển thêm tính năng nghiệp vụ.

Đây là project độc lập, có repo đề xuất `devops-cicd-docker-vps`. Image tạo ra sẽ được dùng lại ở project 2 và 3.

## 2. Đầu vào và giả định

- Backend Spring Boot có sẵn, ví dụ `D:\CodeLearn\Webdev\Projects\Railway-booking-system\project-backend`.
- Xác định Java version, Maven/Gradle, lệnh test/build, cổng ứng dụng, database và các biến môi trường từ source thực tế trước khi viết pipeline.
- Tài khoản GitHub có quyền dùng Actions và GHCR; một VPS Linux, SSH key và khả năng mở firewall. Domain là tùy chọn.
- Chọn cách đưa backend vào repo mới: sao chép một snapshot source kèm commit gốc và ghi nguồn trong README. Không sửa repo gốc nếu chưa có yêu cầu.
- Dùng dữ liệu demo, không sao chép database thật hoặc secret từ ứng dụng cũ. Nếu chạy database trên VPS, chấp nhận giới hạn một máy cho bài lab.

## 3. Phạm vi

- Dockerfile nhiều giai đoạn, Docker Compose cho app và các dependency thực sự cần thiết.
- GitHub Actions: test, build, dependency/image scan, push GHCR và deploy có kiểm soát.
- Quản lý cấu hình và secret; health check; rollback về image đã biết hoạt động tốt.
- Monitoring cơ bản: uptime, trạng thái container, CPU/RAM/disk, log và cảnh báo đơn giản.

## 4. Kiến trúc dự kiến

```text
Pull request -> test + kiểm tra bảo mật
Main/tag -> test -> build image -> scan image -> GHCR
                                             |
                                  deploy qua SSH tới VPS
                                             |
                          reverse proxy -> Spring Boot -> database
                                             |
                                 health check + monitoring
```

Chỉ push/deploy từ nhánh hoặc tag tin cậy. Image có tag theo commit và được ghi lại bằng digest; tránh dùng `latest` làm căn cứ rollback. Dùng reverse proxy và TLS nếu có domain; database không mở ra Internet.

## 5. Đầu việc theo milestone

### M1 — Chuẩn hóa ứng dụng và môi trường local

- Khảo sát source, chạy test/build hiện có; ghi rõ test nào cần database hoặc dịch vụ ngoài.
- Tách cấu hình theo môi trường, tạo `.env.example` chỉ chứa placeholder; giữ secret ngoài Git.
- Viết Dockerfile, `.dockerignore`, Compose và volume cho database nếu cần.
- Cung cấp endpoint kiểm tra sức khỏe; chỉ bổ sung cấu hình/Actuator tối thiểu khi cần.
- Hoàn thành khi một người khác có thể chạy backend từ README bằng dữ liệu demo.

### M2 — Continuous Integration và kiểm tra bảo mật

- Tạo workflow cho pull request và push: test/build, cache dependency, lưu kết quả kiểm thử.
- Nếu backend chưa có test hữu ích, bổ sung smoke/integration test nhỏ cho khả năng khởi động hoặc kết nối dependency; không mở rộng nghiệp vụ.
- Scan dependency, secret và container image bằng công cụ phù hợp; ghi chính sách chặn theo mức độ và cách xử lý ngoại lệ có thời hạn.
- Kiểm chứng một thay đổi làm test fail sẽ chặn pipeline. Chỉ cấp quyền ghi package cho job cần push image.

### M3 — Phát hành image lên GHCR

- Build image sau khi CI đạt yêu cầu; push tag commit và tag release nếu có.
- Ghi digest, commit, thời điểm build vào thông tin release để truy vết.
- Thiết lập quyền đọc package trên VPS nếu image private; dùng credential quyền tối thiểu, không ghi vào log.
- Hoàn thành khi VPS có thể pull đúng image đã kiểm tra.

### M4 — Deploy và rollback

- Chuẩn bị VPS: user deploy, Docker, firewall, SSH key và thư mục cấu hình.
- Viết script deploy: kiểm tra đầu vào, lưu phiên bản trước, pull image, chạy Compose, chờ health check có timeout.
- Chỉ cho phép một lần deploy chạy tại một thời điểm; cấu hình GitHub Environment phù hợp.
- Nếu bản mới không khỏe, khôi phục image trước rồi kiểm tra lại và báo thất bại của lần phát hành.
- Dùng migration tương thích ngược nếu có thay đổi schema. Rollback image không tự rollback dữ liệu; tránh migration phá hủy trong demo.
- Chấp nhận gián đoạn ngắn khi thay container; chưa cần triển khai zero-downtime.

### M5 — Monitoring, runbook và demo

- Theo dõi endpoint, container restart, CPU/RAM/disk; cấu hình log rotation và một kênh cảnh báo thử nghiệm.
- Ghi runbook cho app không lên, hết disk, lỗi database, pull image thất bại và rollback thủ công.
- Ghi cách backup/restore database demo; thử khôi phục ít nhất một lần nếu database nằm trong phạm vi.
- Lưu bằng chứng pipeline, release digest, health check, alert và rollback; che thông tin nhạy cảm.

## 6. Checklist nghiệm thu/demo

- [ ] Clone repo và chạy local theo README được.
- [ ] Pull request lỗi test bị chặn; kết quả scan và chính sách xử lý rõ ràng.
- [ ] Commit hợp lệ tạo được image có tag bất biến và digest trên GHCR.
- [ ] VPS chạy đúng phiên bản, secret không nằm trong Git hoặc log.
- [ ] Demo deploy thành công, sau đó deploy image lỗi health check và rollback thành công.
- [ ] Database giữ dữ liệu qua lần thay container; giới hạn rollback schema được ghi rõ.
- [ ] Dừng app để tạo cảnh báo rồi phục hồi; có log phục vụ điều tra.
- [ ] README có kiến trúc, lệnh thao tác, chi phí VPS và hướng dẫn dọn tài nguyên.

## 7. Cấu trúc repo đề xuất

```text
devops-cicd-docker-vps/
  app/                     # Snapshot backend, ghi rõ commit nguồn
  .github/workflows/       # CI, build/publish, deploy
  docker/                  # Dockerfile và cấu hình liên quan
  deploy/                  # Compose, reverse proxy, .env.example
  scripts/                 # Deploy, health check, rollback, backup
  monitoring/              # Cấu hình uptime/metrics/alert cơ bản
  docs/                    # Kiến trúc, runbook, bằng chứng demo
  README.md
```

## 8. Phạm vi loại trừ

Không thêm chức năng đặt vé, không viết lại frontend, không Kubernetes, Terraform/AWS, HA database hay hệ thống observability đầy đủ. Không cần thay đổi nghiệp vụ để có commit: có thể phát triển pipeline, Dockerfile, test, scan policy, deploy script, monitoring và tài liệu theo từng bước.

## 9. Đầu ra bàn giao cho project sau

Ghi lại image reference dạng `ghcr.io/<owner>/<image>@sha256:<digest>`, kiến trúc CPU, cổng, health endpoint, biến môi trường bắt buộc, dependency, migration và mức tài nguyên quan sát được. Đây là hợp đồng chạy container dùng cho project 2 và 3.

Khi đưa file này cho AI khác: yêu cầu khảo sát source trước, xác nhận các đầu vào còn thiếu, triển khai theo milestone và cập nhật bằng chứng nghiệm thu; không mặc định mọi checklist đã hoàn thành.
