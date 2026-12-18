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

import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.*;

@Epic("AAEM")
@Feature("DomainAdmin")
@Story("Monitoring")
public class DomainAdminMonitoringTest extends BaseTest {

    private MonitoringPage monitoringPage;

    @BeforeMethod
    public void setUp() {
        monitoringPage = new MonitoringPage(page);
        new LoginPage(page)
                .open()
                .login(Role.DOMAIN_ADMIN.username(), Role.DOMAIN_ADMIN.password());

        assertThat(new HomePage(page).getUserMenu()).isVisible();
        monitoringPage.open();
    }

    // Xem danh sách trạm và chuyển trạm
    @Test(description = "[TC-W-XDST-2] Verify DomainAdmin can view station list and switch station")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewStationListPagination() {
        assertThat(monitoringPage.getFirstStationCard()).isVisible();
        assertFalse(monitoringPage.getStationName(0).isBlank(), "First station name cannot be empty");

        if (monitoringPage.getStationCount() > 1) {
            monitoringPage.selectStation(1, monitoringPage.getStationName(1));
            assertThat(monitoringPage.getLatestValuesSection()).isVisible();
        }

        String initialFarm = monitoringPage.getCurrentFarmName();
        List<String> farms = monitoringPage.getAvailableFarms();
        if (farms.size() > 1) {
            String targetFarm = farms.stream()
                    .filter(f -> !f.equals(initialFarm))
                    .findFirst()
                    .orElse(farms.get(1));
            monitoringPage.selectFarm(targetFarm);
            assertEquals(monitoringPage.getCurrentFarmName(), targetFarm,
                    "Switch farm failed");
            if (monitoringPage.getStationCount() > 1) {
                monitoringPage.selectStation(1, monitoringPage.getStationName(1));
                assertThat(monitoringPage.getLatestValuesSection()).isVisible();
            }
        }
    }

    // Xem dữ liệu cảm biến mới nhất
    @Test(description = "[TC-W-XDLCBMN-1] Verify DomainAdmin can view latest sensor data and match API")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewLatestSensorData() {
        monitoringPage.verifyLatestObservationApiStatus();
        String latestTimestamp = monitoringPage.getLatestTimestamp();
        assertFalse(latestTimestamp.isBlank(), "Latest timestamp must not be blank");
        assertTrue(monitoringPage.hasValidSensorData(), "Sensor parameters must be valid (must not contain NaN/null)");
        monitoringPage.verifyLatestDataMatchesApi();
    }

    // Xem dữ liệu cảm biến theo lịch sử
    @Test(description = "[TC-W-XDLCBTLS-2] Verify DomainAdmin can view historical sensor data by date range")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewSensorDataByDateRange() {
        monitoringPage.selectStartDateMinusOneDay();
        monitoringPage.switchToTableView();
        assertThat(monitoringPage.getSensorDataTable()).isVisible();
        assertThat(monitoringPage.getNoDataPlaceholder()).not().isVisible();
        assertTrue(monitoringPage.getDataRowCount() > 0,
                "Data table must display records within the selected date range");
    }

    // Xem dữ liệu cảm biến dạng biểu đồ
    @Test(description = "[TC-W-XDLCBDBD-1] Verify DomainAdmin can view sensor data in chart format ")
    @Severity(SeverityLevel.NORMAL)
    public void testViewSensorDataInChartView() {
        monitoringPage.switchToChartView();
        assertThat(monitoringPage.getSensorChart()).isVisible();
        assertThat(monitoringPage.getNoDataPlaceholder()).not().isVisible();
    }

    // Xem dữ liệu cảm biến dạng bảng
    @Test(description = "[TC-W-XDLCBDB-1] Verify DomainAdmin views sensor data in table format by default")
    @Severity(SeverityLevel.CRITICAL)
    public void testViewSensorDataInTableView() {
        monitoringPage.switchToTableView();
        assertThat(monitoringPage.getSensorDataTable()).isVisible();
        assertThat(monitoringPage.getNoDataPlaceholder()).not().isVisible();
        assertTrue(monitoringPage.getDataRowCount() >= 1,
                "Data table must has at least 1 row");
    }

    // Xuất Excel bảng giá trị cảm biến theo thời gian
    @Test(description = "[TC-W-XEBGTCBTTG-1] Verify DomainAdmin can export sensor data to Excel file")
    @Severity(SeverityLevel.NORMAL)
    public void testExportSensorDataToExcel() {
        monitoringPage.switchToTableView();
        Download download = monitoringPage.clickExportExcel();
        assertNotNull(download, "Download event must not null");
        assertTrue(download.suggestedFilename().endsWith(".xlsx"),
                "File must has .xlsx, current file has: " + download.suggestedFilename());
        assertTrue(download.path().toFile().length() > 0,
                "Size must more than 0 bytes");
    }
}
