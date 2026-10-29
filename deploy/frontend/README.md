# CI/CD frontend lên VPS

Luồng: push `main` → lint/TypeScript → build Docker → GHCR → SSH VPS → Compose
→ healthcheck. Pull request chỉ kiểm tra/build, không publish/deploy.
Giữ nguyên SSR, API routes, Proxy và cookie HttpOnly. Image dùng Next standalone.
Lint hiện là advisory do phần admin có lỗi sẵn; TypeScript và Docker build là
kiểm tra bắt buộc. Sau khi sửa hết lint, bỏ `continue-on-error` ở bước lint.

Hướng dẫn giả định VPS Ubuntu/Debian **x86_64**, đã cài Docker Engine và Compose
plugin có hỗ trợ `up --wait`. Máy ARM cần đổi `platforms` trong workflow.
Docker build chạy trên GitHub, VPS chỉ pull/run nên không cần Node/npm hoặc source frontend.

## 1. Chuẩn bị thư mục và mạng (SSH trên VPS)

```bash
sudo mkdir -p /opt/railway-booking/frontend
sudo chown "$USER:$USER" /opt/railway-booking/frontend
docker network inspect railway-booking >/dev/null 2>&1 || docker network create railway-booking
docker ps --format 'table {{.Names}}\t{{.Ports}}'
```

User deploy phải chạy được Docker. Nếu thêm user vào nhóm `docker`, đăng nhập SSH
lại để nhận nhóm mới. Nhóm này có quyền quản trị tương đương root trên VPS.

Nếu backend đang chạy bằng Docker, nối container backend vào mạng này:

```bash
# Thay TEN_CONTAINER_BACKEND bằng tên thực tế từ docker ps.
docker network connect --alias backend railway-booking TEN_CONTAINER_BACKEND
```

Chỉ chạy connect một lần. Quan trọng: bổ sung mạng external `railway-booking`
và alias `backend` vào Compose/backend deploy script hiện tại để giữ kết nối mỗi
lần tạo lại backend container. Không cần công khai port 8080 ra Internet.
Frontend vẫn khởi động được khi backend chưa sẵn sàng; đăng nhập/API cần backend.

## 2. Copy cấu hình từ máy local

Chạy tại thư mục gốc repo, thay `deploy@VPS_IP` bằng SSH user và IP của bạn:

```powershell
scp deploy/frontend/compose.yml deploy/frontend/deploy-frontend.sh deploy/frontend/nginx.conf deploy/frontend/.env.example deploy@VPS_IP:/opt/railway-booking/frontend/
```

Nếu SSH port khác 22, thêm `-P PORT` vào lệnh scp. Sau đó trên VPS:

```bash
cd /opt/railway-booking/frontend
cp .env.example .env
chmod 600 .env
nano .env
```

Giữ `BACKEND_API_URL=http://backend:8080` nếu backend có alias ở bước 1.
Đây là địa chỉ server nội bộ, không có hậu tố `/api/v1` và không dùng biến
`NEXT_PUBLIC_`. `localhost` trong container frontend chính là frontend.
Nếu backend ở máy khác, đặt origin thực tế có thể truy cập từ container.

Không copy `.env` local vào Docker image. Backend URL được đọc lúc container chạy.
Khi sửa các file `deploy/frontend`, copy lại chúng lên VPS trước lần deploy tiếp theo;
workflow chỉ triển khai image, không tự đồng bộ file cấu hình trên VPS.

## 3. Cho VPS pull GHCR

Nếu package private, tạo GitHub PAT classic có `read:packages` và quyền đọc package.
Đăng nhập GHCR trên VPS bằng **đúng user chạy deploy**:

```bash
read -rsp 'GHCR token: ' GHCR_TOKEN; echo
printf '%s' "$GHCR_TOKEN" | docker login ghcr.io -u YOUR_GITHUB_USERNAME --password-stdin
unset GHCR_TOKEN
```

Package public không cần bước login. GitHub Actions dùng `GITHUB_TOKEN` để push;
không cần đưa PAT đọc package vào workflow. Nếu GHCR báo permission denied khi
push, kiểm tra package đã cho repository này quyền Actions write.

## 4. Dùng lại GitHub Secrets của backend

Frontend dùng SSH password giống workflow backend, không cần tạo SSH key.
Trong GitHub repo → Settings → Secrets and variables → Actions, kiểm tra các
repository secrets đã dùng cho backend; nếu đã có đủ thì không cần tạo thêm:

| Secret | Nội dung |
| --- | --- |
| `VPS_HOST` | IP hoặc hostname VPS |
| `VPS_PORT` | SSH port, thường 22 |
| `VPS_USER` | User đã chuẩn bị Docker/GHCR ở trên |
| `VPS_PASSWORD` | Mật khẩu SSH của user deploy, giống backend |

Job deploy dùng Environment `production`; nếu environment này có required
reviewers thì GitHub sẽ chờ duyệt theo cấu hình đó.

## 5. Chạy lần đầu

Commit các file mới và push/merge vào `main`. Nhánh hiện tại khác `main` có thể mở
PR vào `main` để kiểm tra trước. Khi workflow đã có trên `main`, cũng có thể chạy
Actions → Frontend CI/CD → Run workflow → chọn `main`.

Trên VPS kiểm tra:

```bash
cd /opt/railway-booking/frontend
export FRONTEND_IMAGE="$(cat .current-image)"
docker compose ps
docker compose logs --tail 100 frontend
curl -f http://127.0.0.1:3000/api/health
```

Kết quả health là `{"status":"ok"}`. Health này chỉ xác nhận Next chạy, không
xác nhận backend/database. Kiểm tra thêm đăng nhập và một API thật sau khi có HTTPS.
Deploy lỗi health sẽ phục hồi image thành công trước đó nếu có `.current-image`;
lần đầu lỗi thì chưa có image để phục hồi. Deploy có một khoảng gián đoạn ngắn,
chưa phải zero downtime. Lỗi pull image sẽ dừng trước khi thay container hiện tại.

## 6. Nginx và HTTPS (trước CDN)

Trỏ DNS A của domain về VPS, chỉ bật DNS ở giai đoạn này. Nếu có AAAA, nó cũng phải
trỏ đúng VPS. Cài Nginx/Certbot, cho phép HTTP/HTTPS trong firewall/security group;
giữ SSH được phép truy cập. Port 3000 chỉ bind loopback cho Nginx.

```bash
sudo apt-get update
sudo apt-get install -y nginx certbot python3-certbot-nginx
sudo cp /opt/railway-booking/frontend/nginx.conf /etc/nginx/sites-available/railgo
sudo nano /etc/nginx/sites-available/railgo
# Thay railgo.example.com bằng domain thật trước khi tiếp tục.
sudo ln -s /etc/nginx/sites-available/railgo /etc/nginx/sites-enabled/railgo
sudo nginx -t
sudo systemctl reload nginx
sudo certbot --nginx -d YOUR_DOMAIN
sudo certbot renew --dry-run
```

Không tạo symlink lại nếu đã tồn tại. Mở `https://YOUR_DOMAIN` và kiểm tra đăng
nhập. Cookie production có `Secure`, vì vậy HTTP theo IP chỉ phù hợp kiểm tra
trang/health, chưa phù hợp xác thực đăng nhập.
Mọi request `/api/...` vẫn đi vào Next để giữ lớp quản lý cookie, không chuyển
thẳng các route này sang Spring Boot.

Sau khi chạy ổn mới bật Cloudflare proxy và TLS **Full (strict)**. Không đặt cache
mọi trang; cần bypass API, admin và dữ liệu người dùng. Chi tiết CDN xử lý sau.

## Rollback thủ công

Lấy commit SHA thành công trước đó trong GitHub Actions, rồi chạy trên VPS:

```bash
bash /opt/railway-booking/frontend/deploy-frontend.sh ghcr.io/sondank1010/railway-booking-frontend:FULL_40_CHARACTER_COMMIT_SHA
```

Script khóa để tránh hai deploy chạy cùng lúc. Không xóa image cũ trên GHCR nếu
còn cần rollback. Thay `.env` rồi chạy lại script với image hiện tại để cập nhật env.
