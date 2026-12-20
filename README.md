# Iotlab-Automation-Test

Bộ kiểm thử tự động E2E (Web UI) cho hệ thống **CTU IoT Lab**, gồm 2 phân hệ:

| Phân hệ | Mô tả | URL | Trạng thái |
|---|---|---|---|
| **AAEM** | Quan trắc môi trường | http://qtmt.iotlab.net.vn/ | Login, Monitoring |
| **PPM** | Quản lý quy trình sản xuất (Production Process Management) | https://qlqt.iotlab.net.vn/ | Login (đã có); các chức năng chính — chưa triển khai |

Cả hai đăng nhập qua Keycloak.

## Công nghệ
Java 21 · Maven · Playwright for Java · TestNG · Allure Report · GitHub Actions (+ GitHub Pages, Telegram).

## Cấu trúc
```
src/test/java/iotlab/test
├── base/    BaseTest (vòng đời trình duyệt, chụp ảnh khi fail), BasePage
├── utils/   ConfigReader, Role (AAEM), PpmRole (PPM)
├── pages/
│   ├── aaem/  LoginPage, HomePage, MonitoringPage
│   └── ppm/   PpmLoginPage, PpmHomePage
└── tests/
    ├── aaem/{domainadmin,farmer}/
    └── ppm/   PpmLoginTestBase + {domainadmin,expert,farmer}/
src/test/resources/  config.properties, config.local.properties (git-ignored)
testng.xml (tất cả) · testng-aaem.xml · testng-ppm.xml
```

## Yêu cầu
JDK 21, Maven 3.9+, Google Chrome (chạy local dùng channel `chrome`; CI dùng Chromium).

## Cấu hình
Thứ tự ưu tiên: biến môi trường → `-D` system property → `config.local.properties` → `config.properties`.

Tạo `src/test/resources/config.local.properties` (đã được `.gitignore`, **không commit mật khẩu**):

```properties
HEADLESS=false

# AAEM
DOMAIN_ADMIN_PASSWORD=...
FARMER_PASSWORD=...

# PPM
PPM_DOMAIN_ADMIN_PASSWORD=...   # lua_vinhlong_admin
PPM_EXPERT_PASSWORD=...         # chuyengia1
PPM_FARMER_PASSWORD=...         # nongdan1
```
> Không viết chú thích cùng dòng với giá trị (ví dụ `HEADLESS=false # ...`) vì chú thích sẽ thành một phần của giá trị.

Các khoá khác (xem `config.properties`): `*_BASE_URL`, `*_USERNAME`, `HEADLESS`, `TIMEOUT_MS`, `SLOW_MO_MS`, `INVALID_USERNAME`, `INVALID_PASSWORD`.

## Chạy test
```bash
mvn clean test                                  # tất cả (testng.xml)
mvn clean test -DsuiteXmlFile=testng-aaem.xml   # chỉ AAEM
mvn clean test -DsuiteXmlFile=testng-ppm.xml    # chỉ PPM
mvn test -Dtest=PpmFarmerLoginTest              # một class
mvn test -DHEADLESS=true                        # ghi đè cấu hình
```

## Báo cáo Allure
```bash
mvn allure:serve        # mở báo cáo từ target/allure-results
```
Test fail sẽ tự đính kèm ảnh chụp toàn trang. Mật khẩu được che trong báo cáo.

## CI/CD
`.github/workflows/daily-test.yml` chạy lúc 00:00 (giờ VN) hằng ngày và khi bấm chạy thủ công: chạy test → tạo Allure Report kèm lịch sử → deploy lên nhánh `gh-pages` → gửi Telegram.
GitHub Secrets cần có: `DOMAIN_ADMIN_PASSWORD`, `FARMER_PASSWORD`, `PPM_DOMAIN_ADMIN_PASSWORD`, `PPM_EXPERT_PASSWORD`, `PPM_FARMER_PASSWORD`, `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID`.

## Phạm vi kiểm thử hiện tại
- **AAEM** (DomainAdmin, Farmer): đăng nhập/đăng xuất; quan trắc (danh sách trạm, dữ liệu mới nhất đối chiếu API, lịch sử theo ngày, biểu đồ, bảng, xuất Excel).
- **PPM** (DomainAdmin, Expert, Farmer): đăng nhập hợp lệ, sai mật khẩu, sai tên đăng nhập, để trống, để trống mật khẩu, đăng xuất.
- **PPM — kế hoạch** (theo kịch bản `PPM-KichBanKiemThu`): xem/sao chép/chỉnh sửa/lưu trữ quy trình mẫu & cá nhân, công việc, tài nguyên mẫu/bổ sung, xuất bản quy trình, cài đặt domain, v.v.

## Quy ước viết test
- Page Object trong `pages/<phân hệ>`, test trong `tests/<phân hệ>/<role>`; dùng chung logic giữa các role bằng lớp base (ví dụ `PpmLoginTestBase`).
- Không dùng `waitForTimeout` cứng; chờ theo trạng thái phần tử/response.
- Mô tả test bằng tiếng Anh, gắn `@Epic/@Feature/@Story/@Severity`; mã test case dạng `[TC-...]`.
- Không commit mật khẩu hay token.
