# Học CI ngay trong repo Railway

Bạn có thể học CI với chính tính năng đặt vé đang có. Ví dụ, khi một booking có một vé, backend phải trả về đúng một vé sau khi xác nhận thanh toán. Repo đã có test cho trường hợp này. Việc đầu tiên là chạy test trên máy. Sau đó, bạn giao đúng lệnh đó cho GitHub chạy tự động. Hai người học cùng repo có thể mở cùng một kết quả trong tab **Actions**.

**Workflow `Backend CI/CD` đang có thì sao?** Cứ để nó ở đó trong lúc học. Workflow này chạy khi push thay đổi backend lên `main` hoặc khi bấm chạy thủ công. Nó dùng `-DskipTests` để đóng gói JAR, rồi push image và gọi script trên VPS. Vì vậy, một lần build xanh ở workflow cũ chưa cho biết các test booking có pass hay không. Bài dưới đây thêm một workflow nhỏ chỉ chạy test. Bạn có thể học xong phần này trước khi SSH vào VPS. [Xem workflow hiện tại](../.github/workflows/backend-cicd.yml)

## Bước 1 · Chạy test có sẵn trên máy

Mở PowerShell tại thư mục `Railway-booking-system` đang dùng, rồi chạy:

```powershell
Set-Location project-backend
.\mvnw.cmd -version
.\mvnw.cmd -B '-Dtest=BookingConfirmationTest,PaymentAccessTest' test
```

Lệnh đầu đưa bạn vào thư mục chứa `pom.xml`. Lệnh thứ hai cho biết Maven đang dùng Java nào, hãy kiểm tra dòng **Java version** là **21**. Lệnh cuối chọn hai nhóm test: xác nhận booking sau thanh toán và kiểm tra ai được đọc thông tin payment. Chúng dùng Mockito để mô phỏng repository, nên bước này chạy được ngay cả khi PostgreSQL đang tắt.

Ở commit `91923f00443f`, kết quả đã kiểm tra là **21 test pass**: 13 test booking và 8 test payment. Sau khi chạy, mở một báo cáo để xem kết quả của riêng nhóm booking:

```powershell
Get-Content target/surefire-reports/dev.sondank.projectbackend.service.BookingConfirmationTest.txt
```

**Đạt bước 1 khi** bạn thấy `BUILD SUCCESS` và đọc được số test trong báo cáo. Từ khóa để tìm hiểu là `Maven Wrapper` (chạy Maven theo cấu hình repo), `JUnit` (viết test) và `Surefire` (chạy test và ghi báo cáo). [Test booking](../project-backend/src/test/java/dev/sondank/projectbackend/service/BookingConfirmationTest.java) · [Test payment](../project-backend/src/test/java/dev/sondank/projectbackend/service/PaymentAccessTest.java)

## Bước 2 · Thử một lỗi nhỏ để hiểu vì sao CI báo đỏ

Vẫn ở `project-backend`, mở `BookingConfirmationTest.java`, tìm method `confirmsBookingAndTicketsAndReturnsDetail`. Dữ liệu mẫu của test này có **một vé**. Tạm đổi dòng sau trên máy:

```java
assertEquals(1, response.tickets().size());
```

Đổi số `1` thành `2`, lưu file rồi chạy:

```powershell
.\mvnw.cmd -B '-Dtest=BookingConfirmationTest,PaymentAccessTest' test
$LASTEXITCODE
```

Bạn sẽ thấy `expected: <2> but was: <1>`. Test yêu cầu hai vé trong khi backend trả về một vé, nên Maven báo `BUILD FAILURE` và trả mã `1`. GitHub Actions cũng dùng mã thoát này để đánh dấu bước chạy test bị lỗi.

**Đổi lại đúng con số vừa sửa thành `1`** và chạy lại hai lệnh trên. Kết quả mong đợi là test xanh và mã `0`. Kiểm tra bằng `git diff -- src/test/java/dev/sondank/projectbackend/service/BookingConfirmationTest.java` để biết còn thay đổi nào trong file. Toàn bộ thử nghiệm này diễn ra local, chưa cần commit, push hay tạo nhánh.

**Đạt bước 2 khi** bạn đã thấy cả hai kết quả và giải thích được dòng expected/actual. Từ khóa là `assertion` (điều test mong đợi) và `exit code` (mã thoát của lệnh).

## Bước 3 · Để GitHub chạy đúng lệnh đó

Quay về gốc repo bằng `Set-Location ..`. Tạo file **`.github/workflows/backend-ci.yml`**, đặt cạnh file `backend-cicd.yml` đang có. Nội dung ban đầu chỉ cần như sau:

```yaml
name: Backend CI

on:
  workflow_dispatch:
  pull_request:
    branches: [main]

permissions:
  contents: read

jobs:
  unit-tests:
    name: Railway backend unit tests
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v6
      - uses: actions/setup-java@v5
        with:
          distribution: temurin
          java-version: '21'
          cache: maven
          cache-dependency-path: project-backend/pom.xml

      - name: Test booking and payment
        working-directory: project-backend
        run: ./mvnw -B '-Dtest=BookingConfirmationTest,PaymentAccessTest' test
```

Đọc workflow theo thứ tự nó chạy:

1. **`on`** quy định khi nào chạy. `workflow_dispatch` cho phép bấm chạy tay. `pull_request` tự chạy khi mở hoặc cập nhật PR hướng tới `main`.
2. **`runs-on`** chọn máy Ubuntu do GitHub cấp cho lần chạy này. `checkout` đưa source lên máy đó, rồi `setup-java` chuẩn bị JDK 21. `cache: maven` giúp các lần sau tận dụng lại dependency đã tải.
3. **`working-directory`** cho runner biết phải đứng trong `project-backend`. **`run`** chính là lệnh ở bước 1. Trên Ubuntu, Maven Wrapper có tên `./mvnw`.
4. **`permissions: contents: read`** đủ để job đọc source. Job này chỉ chạy test nên không cần mật khẩu VPS.

**Chạy lần đầu.** Đưa file workflow lên `main` theo cách repo vẫn nhận thay đổi. Nếu bạn thường dùng giao diện GitHub, có thể chọn **Add file → Create new file** tại gốc repo và dán YAML ở trên. Chỉ đưa file workflow mới và hướng dẫn này nếu muốn chia sẻ. Các đường dẫn đó nằm ngoài bộ lọc deploy hiện tại. Riêng thay đổi trong `project-backend/**` được push lên `main` có thể kích hoạt deploy, nên lỗi cố ý ở bước 2 chỉ thử local.

Khi workflow đã có trên nhánh mặc định, vào **Actions → Backend CI → Run workflow**, chọn `main` rồi chạy. Mở job **Railway backend unit tests**, sau đó mở bước **Test booking and payment**. Bạn có thể gửi đường dẫn lần chạy này cho người học cùng để cả hai cùng xem log. [GitHub hướng dẫn chạy workflow thủ công](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow)

**Đạt bước 3 khi** một lần chạy trên GitHub trả về cùng kết quả với máy bạn. Đến đây bạn đã có bài CI đầu tiên trong repo Railway.

## Bước 4 · Khi muốn thấy CI chặn một thay đổi lỗi trước khi merge

Bước này dùng **một PR thử trong chính repo Railway**. Bạn có thể để dành đến khi muốn học cơ chế chặn merge. Ba bước trên đủ để chạy test local và xem kết quả trên GitHub.

1. Sau lần chạy xanh đầu tiên, người có quyền quản trị vào **Settings → Rules → Rulesets**, tạo hoặc sửa rule cho `main`. Bật **Require a pull request before merging** và **Require status checks to pass**, chọn **Railway backend unit tests**, đặt rule ở trạng thái **Active**. Tính năng này phụ thuộc gói GitHub và repo public/private. [GitHub về required checks](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/about-protected-branches)
2. Khi có PR vào `main`, thử đổi kỳ vọng một vé thành hai vé trên PR như bước 2. Mở tab **Checks** và đọc lỗi. Quay về cuối PR để xem GitHub báo merge bị chặn. **Check đỏ** chứng minh test đã bắt được lỗi. **Merge bị chặn** chứng minh rule đang có tác dụng.
3. Sửa kỳ vọng về `1` trên **cùng PR**. Giữ link lần chạy đỏ và lần chạy xanh. Nếu PR chỉ phục vụ demo, đóng PR sau khi quan sát kết quả.

**Đạt bước 4 khi** bạn chỉ được test nào fail, lý do fail và commit nào đã sửa nó. Từ khóa là `pull request`, `status check` và `branch protection`.

## Bước 5 · Chạy toàn bộ test với PostgreSQL như IntraKnow

Hai test đầu dùng mock. Trong repo còn có `ProjectBackendApplicationTests.contextLoads()` khởi động Spring thật. Lúc này CI cần một database riêng cho lần chạy. IntraKnow có một ví dụ dễ học: khởi động PostgreSQL tạm, đợi tới khi truy vấn `SELECT 1` thành công trên đúng database, chạy test rồi giữ báo cáo để đọc khi có lỗi. [CI của IntraKnow](https://github.com/minhnq182012/IntraKnow/blob/3d1de788d06d4f42f8c8f10e0ec32a854bd08003/.github/workflows/ci.yml)

1. Thử trước với một PostgreSQL trống dành cho lab. Schema tạo bảng ban đầu nằm ở `db/snapshot2/db_snapshot2.1_forPostgres.sql`. Migration `V1` đã dùng `ALTER TABLE public.app_user`, nên phải có bảng `app_user` trước khi chạy Flyway. [Schema gốc](../db/snapshot2/db_snapshot2.1_forPostgres.sql) · [Migration V1](../project-backend/src/main/resources/db/migration/V1__add_app_user_role.sql)
2. Chuẩn bị profile dùng riêng cho test, trỏ kết nối tới DB lab và cung cấp cấu hình auth phù hợp cho Spring context. File `application-test.yaml` hiện chỉ có comment. Từ `project-backend`, chạy `.\mvnw.cmd -B verify` và xem cả `contextLoads` có pass hay không.
3. Khi chạy được từ DB trắng trên máy, đưa các bước đó vào một job có `services.postgres` trên GitHub Actions. Học thêm cách dùng `actions/upload-artifact` với `if: always()` để lấy báo cáo Surefire kể cả khi test đỏ. [PostgreSQL trong GitHub Actions](https://docs.github.com/en/actions/tutorials/use-containerized-services/create-postgresql-service-containers)

**Đạt bước 5 khi** một runner mới có thể khởi tạo DB và chạy toàn bộ test mà không cần dùng dữ liệu trên VPS. Từ khóa là `integration test`, `service container`, `Flyway baseline` và `artifact`.

## Bước 6 · Kiểm tra bảo mật và ứng dụng Dependabot

**Bài quét bảo mật.** Học từ IntraKnow cách dùng **Gitleaks** để tìm secret và **Trivy** để quét thư viện trong image. Với Dockerfile hiện tại, cần đóng gói JAR trong `project-backend/target` trước khi build image. Hãy quét một image ngay trên runner, lưu báo cáo và thử một quy tắc đơn giản, chẳng hạn báo lỗi nếu có finding `CRITICAL` đã có bản vá. Dùng một báo cáo mẫu để thử quy tắc. Nếu scanner không tạo được báo cáo, job cũng cần báo lỗi để bạn biết lần quét chưa hoàn thành. [Workflow bảo mật của IntraKnow](https://github.com/minhnq182012/IntraKnow/blob/3d1de788d06d4f42f8c8f10e0ec32a854bd08003/.github/workflows/security-scan.yml)

**Bài Dependabot.** Giả sử thư viện trong `pom.xml` có bản cập nhật. Bạn muốn GitHub tự mở PR để mình đọc thay đổi và xem test có còn xanh. Tạo file **`.github/dependabot.yml`** ở gốc repo với nội dung:

```yaml
version: 2
updates:
  - package-ecosystem: maven
    directory: /project-backend
    schedule:
      interval: weekly
  - package-ecosystem: docker
    directory: /project-backend
    schedule:
      interval: weekly
  - package-ecosystem: github-actions
    directory: /
    schedule:
      interval: weekly
```

`package-ecosystem` cho bot biết cần theo dõi Maven, Docker hay GitHub Actions. `directory` trỏ đến nơi đặt file cấu hình của từng loại. `schedule.interval` đặt lịch kiểm tra bản mới. Sau khi file có trên nhánh mặc định, mở log của Dependabot để xem kết quả. Khi có PR cập nhật, workflow ở bước 3 sẽ kiểm tra lại booking và payment. Một lần kiểm tra có thể thành công mà không có PR nếu không có phiên bản phù hợp để cập nhật. [Các field của Dependabot](https://docs.github.com/en/code-security/reference/supply-chain-security/dependabot-options-reference)

Muốn nhận cảnh báo khi thư viện có lỗ hổng, kiểm tra thêm **Dependency graph**, **Dependabot alerts** và **Dependabot security updates** trong Settings của repo. Bot có thể mở PR vá khi có bản sửa phù hợp. Đọc diff và kết quả test trước khi merge, vì thay đổi POM hoặc Dockerfile backend trên `main` có thể kích hoạt CD hiện tại. [Cấu hình security updates](https://docs.github.com/en/code-security/how-tos/secure-your-supply-chain/secure-your-dependencies/configure-security-updates) · [Ví dụ Dependabot của IntraKnow](https://github.com/minhnq182012/IntraKnow/blob/3d1de788d06d4f42f8c8f10e0ec32a854bd08003/.github/dependabot.yml)

**Ý tưởng từ LaTeX.** Workflow backup chạy tay hoặc theo lịch, tạo bản sao rồi kiểm tra chính bản sao vừa tạo. Bạn có thể áp dụng cùng cách vào security scan: chạy tay để học cách đọc một báo cáo, rồi thêm `schedule` để quét định kỳ. Advisory mới có thể xuất hiện dù repo chưa có thêm commit. [Workflow backup của LaTeX](https://github.com/latexEditor/latex-editor/blob/d64aa806119b949164486ad43162e00e4cba629e/.github/workflows/cloud-backup.yml)

**Đạt bước 6 khi** bạn đọc được một báo cáo quét, giải thích được quy tắc nào khiến CI đỏ và tìm được kết quả lần kiểm tra dependency của bot.

**Buổi đầu chỉ cần làm bước 1 đến bước 3.** Kết quả cụ thể là một test bạn đã thấy đỏ rồi xanh trên máy, cùng một đường dẫn GitHub Actions xanh mà cả hai có thể mở. SSH, deploy image, kiểm tra health và rollback sẽ là bài CD tiếp theo.
