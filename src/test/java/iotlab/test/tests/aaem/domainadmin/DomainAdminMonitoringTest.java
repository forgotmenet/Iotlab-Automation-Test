package iotlab.test.tests.aaem.domainadmin;

import com.microsoft.playwright.Download;
import io.qameta.allure.*;
import iotlab.test.base.BaseTest;
import iotlab.test.pages.aaem.HomePage;
import iotlab.test.pages.aaem.LoginPage;
import iotlab.test.pages.aaem.MonitoringPage;
import iotlab.test.utils.Role;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.*;

@Epic("AAEM")
@Feature("DomainAdmin")
@Story("Monitoring")
public class DomainAdminMonitoringTest extends BaseTest {

    private MonitoringPage monitoringPage;

    @BeforeMethod
    public void setUp() {
        // Tiền điều kiện: Đăng nhập quyền DomainAdmin và mở màn hình Quan trắc
        new LoginPage(page)
                .open()
                .login(Role.DOMAIN_ADMIN.username(), Role.DOMAIN_ADMIN.password());

        assertThat(new HomePage(page).getUserMenu()).isVisible();

        monitoringPage = new MonitoringPage(page);
        monitoringPage.open();
    }

    // --- TEST CASE 1: Xem danh sách trạm (TC-W-XDST-2) ---
    @Test(description = "Verify DomainAdmin can view station list and switch station via pagination [TC-W-XDST-2]")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewStationListPagination() {
        // 1. Carousel trạm phải hiển thị trên giao diện
        assertThat(monitoringPage.getStationCarouselCard()).isVisible();

        // 2. Tên trạm phải có nội dung không được rỗng
        assertThat(monitoringPage.getStationNameTitle()).not().isEmpty();

        // 3. Nếu danh sách có nhiều hơn 1 trạm (phân trang > 1) -> kiểm tra chuyển trạm
        if (monitoringPage.getCarouselPageCount() > 1) {
            assertThat(monitoringPage.getActiveCarouselPageBtn()).hasText("1");
            monitoringPage.clickNextStation();
            // Nút trang 2 phải trở thành active (không phụ thuộc vào tên trạm tránh trường hợp trùng tên)
            assertThat(monitoringPage.getActiveCarouselPageBtn()).hasText("2");
        }
    }

    // --- TEST CASE 2: Xem dữ liệu cảm biến mới nhất (TC-W-XDLCBMN-1) ---
    @Test(description = "Verify DomainAdmin can view latest sensor data on carousel and match table [TC-W-XDLCBMN-1]")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewLatestSensorData() {
        // 1. Kiểm tra API latest phải hoạt động bình thường (200 OK) với DomainAdmin
        monitoringPage.verifyLatestObservationApiStatus();

        // 2. Thiết lập khoảng ngày lịch sử để nạp dữ liệu vào bảng (xử lý cả acc trạm cũ)
        monitoringPage.setHistoryDateRange();

        // 2. Lấy timestamp từ carousel trạm
        String carouselTimestamp = monitoringPage.getLatestTimestamp();
        assertFalse(carouselTimestamp.isBlank(), "Mốc thời gian trên carousel không được để trống");
        assertTrue(monitoringPage.hasValidSensorData(), "Các thông số cảm biến trên carousel phải hợp lệ (không chứa NaN/null)");

        // 3. Bảng phải có dữ liệu thực tế
        assertTrue(monitoringPage.hasTableData(), "Bảng phải hiển thị dữ liệu sau khi lọc lịch sử");

        // 4. Mốc thời gian dòng đầu của bảng phải khớp với mốc thời gian trên carousel
        String tableFirstRowTimestamp = monitoringPage.getFirstRowTimestamp();
        assertEquals(tableFirstRowTimestamp, carouselTimestamp,
                "Dữ liệu cảm biến mới nhất trên carousel và dòng đầu tiên của bảng phải khớp nhau");
    }

    // --- TEST CASE 3: Xem dữ liệu cảm biến theo lịch sử (TC-W-XDLCBTLS-2) ---
    @Test(description = "Verify DomainAdmin can view historical sensor data by date range [TC-W-XDLCBTLS-2]")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewSensorDataByDateRange() {
        // 1. Áp dụng khoảng thời gian 14 ngày tính từ mốc mới nhất
        monitoringPage.setHistoryDateRange();

        // 2. Không còn hiển thị hình ảnh placeholder "Không có dữ liệu"
        assertThat(monitoringPage.getNoDataImage()).not().isVisible();

        // 3. Phải có ít nhất 1 dòng dữ liệu lịch sử trong bảng
        assertTrue(monitoringPage.getDataRowCount() > 0,
                "Bảng dữ liệu phải hiển thị các bản ghi trong khoảng ngày đã chọn");
    }

    // --- TEST CASE 4: Xem dữ liệu cảm biến dạng biểu đồ (TC-W-XDLCBDBD-1) ---
    @Test(description = "Verify DomainAdmin can view sensor data in chart format [TC-W-XDLCBDBD-1]")
    @Severity(SeverityLevel.NORMAL)
    public void testViewSensorDataInChartView() {
        // 1. Đảm bảo dữ liệu đã được lọc đúng khung thời gian
        monitoringPage.setHistoryDateRange();

        // 2. Bấm chuyển sang dạng biểu đồ
        monitoringPage.switchToChartView();

        // 3. Biểu đồ Highcharts hiển thị thành công
        assertThat(monitoringPage.getSensorChart()).isVisible();
        assertThat(monitoringPage.getNoDataImage()).not().isVisible();
    }

    // --- TEST CASE 5: Xem dữ liệu cảm biến dạng bảng (TC-W-XDLCBDB-1) ---
    @Test(description = "Verify DomainAdmin views sensor data in table format by default [TC-W-XDLCBDB-1]")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewSensorDataInTableView() {
        // 1. Thiết lập khoảng ngày lịch sử
        monitoringPage.setHistoryDateRange();

        // 2. Mặc định bảng dữ liệu được hiển thị
        assertThat(monitoringPage.getSensorDataTable()).isVisible();
        assertThat(monitoringPage.getNoDataImage()).not().isVisible();

        // 3. Bảng có ít nhất một dòng dữ liệu
        assertTrue(monitoringPage.getDataRowCount() >= 1,
                "Bảng dữ liệu quan trắc phải có ít nhất 1 dòng giá trị");
    }

    // --- TEST CASE 6: Xuất Excel bảng giá trị cảm biến theo thời gian (TC-W-XEBGTCBTTG-1) ---
    @Test(description = "Verify DomainAdmin can export sensor data to Excel file [TC-W-XEBGTCBTTG-1]")
    @Severity(SeverityLevel.NORMAL)
    public void testExportSensorDataToExcel() {
        // 1. Đảm bảo bảng có dữ liệu để xuất
        monitoringPage.setHistoryDateRange();

        // 2. Thực hiện click Xuất Excel và bắt download event
        Download download = monitoringPage.clickExportExcel();

        // 3. Kiểm tra file tải về thành công
        assertNotNull(download, "Download event không được null");
        assertTrue(download.suggestedFilename().endsWith(".xlsx"),
                "File tải về phải có đuôi .xlsx, thực tế nhận được: " + download.suggestedFilename());
        assertTrue(download.path().toFile().length() > 0,
                "Kích thước file Excel tải về phải lớn hơn 0 bytes");
    }
}
