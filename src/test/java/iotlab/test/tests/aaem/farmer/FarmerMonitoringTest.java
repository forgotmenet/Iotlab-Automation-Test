package iotlab.test.tests.aaem.farmer;

import com.microsoft.playwright.Download;
import io.qameta.allure.*;
import iotlab.test.base.BaseTest;
import iotlab.test.pages.aaem.HomePage;
import iotlab.test.pages.aaem.LoginPage;
import iotlab.test.pages.aaem.MonitoringPage;
import iotlab.test.utils.Role;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.*;

@Epic("AAEM")
@Feature("Farmer")
@Story("Monitoring")
public class FarmerMonitoringTest extends BaseTest {

    private MonitoringPage monitoringPage;

    @BeforeMethod
    public void setUp() {
        // Khởi tạo trước để listener bắt được request API ngay từ lúc đăng nhập
        monitoringPage = new MonitoringPage(page);

        // Tiền điều kiện: Đăng nhập quyền Farmer và mở màn hình Quan trắc
        new LoginPage(page)
                .open()
                .login(Role.FARMER.username(), Role.FARMER.password());

        assertThat(new HomePage(page).getUserMenu()).isVisible();

        monitoringPage.open();
    }

    // --- TEST CASE 1: Xem danh sách trạm và chuyển trạm (TC-W-XDST-1) ---
    @Test(description = "[TC-W-XDST-1] Verify Farmer can view station list and switch station")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewStationListPagination() {
        // 1. Danh sách trạm phải hiển thị ít nhất 1 trạm
        assertThat(monitoringPage.getFirstStationCard()).isVisible();
        assertFalse(monitoringPage.getStationName(0).isBlank(), "Tên trạm đầu tiên không được để trống");

        // 2. Nếu có nhiều hơn 1 trạm -> click chuyển sang trạm thứ 2
        if (monitoringPage.getStationCount() > 1) {
            monitoringPage.selectStation(1, monitoringPage.getStationName(1));
            assertThat(monitoringPage.getLatestValuesSection()).isVisible();
        }

        // 3. Nếu có nhiều hơn 1 Farm -> chọn Farm khác và kiểm tra chuyển Farm thành công
        String initialFarm = monitoringPage.getCurrentFarmName();
        List<String> farms = monitoringPage.getAvailableFarms();
        if (farms.size() > 1) {
            String targetFarm = farms.stream()
                    .filter(f -> !f.equals(initialFarm))
                    .findFirst()
                    .orElse(farms.get(1));
            monitoringPage.selectFarm(targetFarm);
            assertEquals(monitoringPage.getCurrentFarmName(), targetFarm,
                    "Farm hiển thị trên dropdown phải đổi sang Farm vừa chọn");

            // 4. Kiểm tra và chọn trạm trên Farm mới vừa chuyển sang
            if (monitoringPage.getStationCount() > 1) {
                monitoringPage.selectStation(1, monitoringPage.getStationName(1));
                assertThat(monitoringPage.getLatestValuesSection()).isVisible();
            }
        }
    }

    // --- TEST CASE 2: Xem dữ liệu cảm biến mới nhất (TC-W-XDLCBMN-2) ---
    @Test(description = "Verify Farmer can view latest sensor data and match table [TC-W-XDLCBMN-2]")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewLatestSensorData() {
        // 1. Kiểm tra API latest của Farmer -> phát hiện lỗi phân quyền 403 Forbidden (nếu có)
        monitoringPage.verifyLatestObservationApiStatus();

        // 2. Thiết lập khoảng ngày lịch sử để nạp dữ liệu vào bảng (xử lý cả acc trạm cũ)
        monitoringPage.setHistoryDateRange();

        // 3. Lấy timestamp từ khối Giá trị mới nhất
        String latestTimestamp = monitoringPage.getLatestTimestamp();
        assertFalse(latestTimestamp.isBlank(), "Mốc thời gian mới nhất không được để trống");
        assertTrue(monitoringPage.hasValidSensorData(), "Các thông số cảm biến phải hợp lệ (không chứa NaN/null)");

        // 4. Bảng phải có dữ liệu thực tế
        assertTrue(monitoringPage.hasTableData(), "Bảng phải hiển thị dữ liệu sau khi lọc lịch sử");

        // 5. Dòng đầu tiên của bảng phải có timestamp hợp lệ
        String tableFirstRowTimestamp = monitoringPage.getFirstRowTimestamp();
        assertFalse(tableFirstRowTimestamp.isBlank(), "Mốc thời gian dòng đầu tiên của bảng không được để trống");
    }

    // --- TEST CASE 3: Xem dữ liệu cảm biến theo lịch sử (TC-W-XDLCBTLS-1) ---
    @Test(description = "Verify Farmer can view historical sensor data by date range [TC-W-XDLCBTLS-1]")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewSensorDataByDateRange() {
        // 1. Áp dụng khoảng thời gian 14 ngày tính từ mốc mới nhất
        monitoringPage.setHistoryDateRange();

        // 2. Không còn hiển thị thông báo "Không có dữ liệu"
        assertThat(monitoringPage.getNoDataPlaceholder()).not().isVisible();

        // 3. Phải có ít nhất 1 dòng dữ liệu lịch sử trong bảng
        assertTrue(monitoringPage.getDataRowCount() > 0,
                "Bảng dữ liệu phải hiển thị các bản ghi trong khoảng ngày đã chọn");
    }

    // --- TEST CASE 4: Xem dữ liệu cảm biến dạng biểu đồ (TC-W-XDLCBDBD-2) ---
    @Test(description = "Verify Farmer can view sensor data in chart format [TC-W-XDLCBDBD-2]")
    @Severity(SeverityLevel.NORMAL)
    public void testViewSensorDataInChartView() {
        // 1. Đảm bảo dữ liệu đã được lọc đúng khung thời gian
        monitoringPage.setHistoryDateRange();

        // 2. Bấm chuyển sang dạng biểu đồ
        monitoringPage.switchToChartView();

        // 3. Biểu đồ ApexCharts hiển thị thành công
        assertThat(monitoringPage.getSensorChart()).isVisible();
        assertThat(monitoringPage.getNoDataPlaceholder()).not().isVisible();
    }

    // --- TEST CASE 5: Xem dữ liệu cảm biến dạng bảng (TC-W-XDLCBDB-2) ---
    @Test(description = "Verify Farmer views sensor data in table format by default [TC-W-XDLCBDB-2]")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewSensorDataInTableView() {
        // 1. Thiết lập khoảng ngày lịch sử
        monitoringPage.setHistoryDateRange();

        // 2. Mặc định bảng dữ liệu được hiển thị
        assertThat(monitoringPage.getSensorDataTable()).isVisible();
        assertThat(monitoringPage.getNoDataPlaceholder()).not().isVisible();

        // 3. Bảng có ít nhất một dòng dữ liệu
        assertTrue(monitoringPage.getDataRowCount() >= 1,
                "Bảng dữ liệu quan trắc phải có ít nhất 1 dòng giá trị");
    }

    // --- TEST CASE 6: Xuất Excel bảng giá trị cảm biến theo thời gian (TC-W-XEBGTCBTTG-2) ---
    @Test(description = "Verify Farmer can export sensor data to Excel file [TC-W-XEBGTCBTTG-2]")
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
