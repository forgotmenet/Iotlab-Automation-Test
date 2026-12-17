package iotlab.test.pages.aaem;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.qameta.allure.Allure;
import io.qameta.allure.Step;
import iotlab.test.base.BasePage;
import org.testng.Assert;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class MonitoringPage extends BasePage {

    // 1. LOCATOR
    // 1.1. Navigator
    private final Locator sidebarToggleBtn = page.locator("header .MuiAvatar-root")
            .filter(new Locator.FilterOptions().setHas(page.locator("svg.tabler-icon-menu-2")))
            .first();
    private final Locator monitoringSidebarBtn = page.getByRole(AriaRole.BUTTON,
            new Page.GetByRoleOptions().setName(Pattern.compile("^\\s*(quan trắc|monitoring)\\s*$", Pattern.CASE_INSENSITIVE)))
            .first();

    // 1.2. Farm combobox
    private final Locator farmDropdown = page.locator("[role='combobox']").first();

    // 1.3. Station list in a farm block
    private final Locator stationListSection = page.locator(".MuiAccordion-root, .MuiCard-root")
            .filter(new Locator.FilterOptions()
                    .setHasText(Pattern.compile("các trạm quan trắc|monitoring stations", Pattern.CASE_INSENSITIVE)))
            .first();
    private final Locator stationCards = stationListSection.locator(".MuiStack-root > div.MuiBox-root");
    private final Locator firstStationCard = stationCards.first();

    // 1.4. Latest values block
    private final Locator latestValuesSection = page.locator(".MuiCard-root, .MuiPaper-root")
            .filter(new Locator.FilterOptions()
                    .setHasText(Pattern.compile("giá trị mới nhất|latest values", Pattern.CASE_INSENSITIVE)))
            .first();
    private final Locator latestTimestampChip = latestValuesSection.locator(".MuiChip-label").first();
    private final Locator latestSensorRows = latestValuesSection.locator(".MuiStack-root > .MuiBox-root");

    // 1.5. Date time picker & Table view toggle
    private final Locator startDatePickerBtn = page.locator("button[aria-label^='Choose date']").first();
    private final Locator endDatePickerBtn = page.locator("button[aria-label^='Choose date']").nth(1);
    private final Locator toggleChartViewBtn = page.locator("button[title='Biểu đồ'], button[title='Chart']").first();
    private final Locator toggleTableViewBtn = page.locator("button[title='Bảng'], button[title='Table']").first();

    // 1.6. Data & Export data
    private final Locator sensorChart = page.locator(".apexcharts-canvas, svg.apexcharts-svg").first();
    private final Locator sensorDataTable = page.locator("table").first();
    private final Locator dataTableRows = sensorDataTable.locator("tbody tr");
    private final Locator firstRowTimestamp = dataTableRows.first().locator("td").first();
    private final Locator exportExcelBtn = page.getByText(Pattern.compile("^\\s*(xuất excel|export excel)\\s*$", Pattern.CASE_INSENSITIVE)).first();
    private final Locator noDataPlaceholder = page.getByText(
            Pattern.compile("không có dữ liệu trong khoảng thời gian đã chọn|no data in the selected time range", Pattern.CASE_INSENSITIVE))
            .first();

    // 1.7. Calendar Popup
    private final Locator calendarPopup = page.locator("[role='dialog'].MuiPickersPopper-root")
            .or(page.locator("[role='dialog']"))
            .or(page.locator(".MuiPickersPopper-root"))
            .first();
    private final Locator calendarMonthYearLabel = calendarPopup.locator(".MuiPickersCalendarHeader-label").first();
    private final Locator prevMonthBtn = calendarPopup.getByRole(AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(Pattern.compile("Previous month|Tháng trước", Pattern.CASE_INSENSITIVE))).first();
    private final Locator nextMonthBtn = calendarPopup.getByRole(AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(Pattern.compile("Next month|Tháng sau", Pattern.CASE_INSENSITIVE))).first();

    // 2. NETWORK TRACKING
    private static final ThreadLocal<Integer> latestApiStatus = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<String> latestApiUrl = ThreadLocal.withInitial(() -> "");
    private static final ThreadLocal<String> latestApiErrorBody = ThreadLocal.withInitial(() -> "");

    public static void setLatestApiInfo(int status, String url, String body) {
        latestApiStatus.set(status);
        latestApiUrl.set(url);
        latestApiErrorBody.set(body != null ? body : "");
    }

    public MonitoringPage(Page page) {
        super(page);

        page.onResponse(response -> {
            String url = response.url();
            if (url.contains("latest")) {
                int status = response.status();
                String body = "";
                if (status >= 400) {
                    try {
                        body = response.text();
                    } catch (Exception ignored) {}
                }
                setLatestApiInfo(status, url, body);
            }
        });
    }

    @Step("Verify latest observation API availability")
    public void verifyLatestObservationApiStatus() {
        int status = latestApiStatus.get();
        if (status >= 400) {
            String errorMsg = String.format(
                    "[Backend API Failure] HTTP %d %s | Endpoint: %s | Response: %s",
                    status,
                    status == 403 ? "Forbidden" : "Error",
                    latestApiUrl.get(),
                    latestApiErrorBody.get().isBlank() ? "empty" : latestApiErrorBody.get()
            );
            Allure.attachment("Backend API Error", errorMsg);
            Assert.fail(errorMsg);
        }
    }

    // 3. ACTIONS & NAVIGATION
    @Step("Open Monitoring page from Sidebar")
    public MonitoringPage open() {
        if (!monitoringSidebarBtn.isVisible() && sidebarToggleBtn.isVisible()) {
            click(sidebarToggleBtn);
        }
        click(monitoringSidebarBtn);
        page.waitForURL(Pattern.compile(".*/monitoring.*"));
        farmDropdown.waitFor();
        return this;
    }

    @Step("Choose farm: {farmName}")
    public void selectFarm(String farmName) {
        click(farmDropdown);
        page.getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName(farmName)).first().click();
        page.waitForTimeout(600);
    }

    public String getCurrentFarmName() {
        return farmDropdown.innerText().trim();
    }

    public List<String> getAvailableFarms() {
        click(farmDropdown);
        Locator options = page.getByRole(AriaRole.OPTION);
        options.first().waitFor();
        List<String> farms = options.allInnerTexts().stream()
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
        page.keyboard().press("Escape");
        return farms;
    }

    @Step("Choose station: {stationName} (index: {index}) in station list")
    public void selectStation(int index, String stationName) {
        stationCards.nth(index).click();
        page.waitForTimeout(600);
    }

    @Step("Chuyển sang chế độ xem 'Dạng biểu đồ'")
    public void switchToChartView() {
        click(toggleChartViewBtn);
        sensorChart.or(noDataPlaceholder).first().waitFor();
    }

    @Step("Chuyển sang chế độ xem 'Dạng bảng'")
    public void switchToTableView() {
        click(toggleTableViewBtn);
        sensorDataTable.or(noDataPlaceholder).first().waitFor();
    }

    @Step("Bấm nút Xuất Excel và chờ tải file về máy")
    public Download clickExportExcel() {
        exportExcelBtn.waitFor();
        return page.waitForDownload(() -> click(exportExcelBtn));
    }


    // ---- 3-Internal: Calendar UI Helpers (private) --------------------------

    private void navigateCalendarToMonth(YearMonth targetMonth) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
        int maxAttempts = 24;

        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            String headerText = calendarMonthYearLabel.innerText().trim();
            YearMonth current = YearMonth.parse(headerText, fmt);
            if (current.equals(targetMonth)) {
                page.waitForTimeout(300);
                return;
            }

            if (current.isBefore(targetMonth)) {
                nextMonthBtn.click();
            } else {
                prevMonthBtn.click();
            }
            page.waitForTimeout(400);
        }
        throw new RuntimeException("Không thể điều hướng đến tháng: " + targetMonth);
    }

    private void setDatePickerValue(Locator pickerBtn, LocalDate date,
                                    boolean setTime, int hour12, int minute, String amPm) {
        pickerBtn.click();
        calendarPopup.waitFor();

        navigateCalendarToMonth(YearMonth.from(date));

        // Click ngày khả dụng trên calendar grid
        calendarPopup.locator("button[role='gridcell']:not(.Mui-disabled):not([disabled]), button.MuiPickersDay-root:not(.Mui-disabled):not([disabled])")
                .filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + date.getDayOfMonth() + "\\s*$")))
                .first()
                .click();

        if (setTime) {
            calendarPopup.getByRole(AriaRole.OPTION,
                    new Locator.GetByRoleOptions().setName(Pattern.compile("^" + hour12 + "(\\s*(hours|giờ))?$", Pattern.CASE_INSENSITIVE)))
                    .first().click();

            calendarPopup.getByRole(AriaRole.OPTION,
                    new Locator.GetByRoleOptions()
                            .setName(Pattern.compile("^" + minute + "(\\s*(minutes|phút))?$", Pattern.CASE_INSENSITIVE)))
                    .first().click();

            calendarPopup.getByRole(AriaRole.OPTION,
                    new Locator.GetByRoleOptions().setName(amPm))
                    .first().click();

            try {
                calendarPopup.waitFor(new Locator.WaitForOptions()
                        .setState(WaitForSelectorState.HIDDEN)
                        .setTimeout(2000));
            } catch (Exception ignored) {}
        } else {
            Locator okBtn = calendarPopup.getByRole(AriaRole.BUTTON,
                    new Locator.GetByRoleOptions().setName(Pattern.compile("OK|Xác nhận|Đồng ý", Pattern.CASE_INSENSITIVE))).first();
            if (okBtn.isVisible()) {
                okBtn.click();
            }
            try {
                calendarPopup.waitFor(new Locator.WaitForOptions()
                        .setState(WaitForSelectorState.HIDDEN)
                        .setTimeout(2000));
            } catch (Exception ignored) {}
        }
    }

    @Step("Thiết lập khoảng ngày lịch sử dựa trên dữ liệu mới nhất")
    public void setHistoryDateRange() {
        String rawTimestamp = getLatestTimestamp();

        if (rawTimestamp == null || rawTimestamp.isBlank()
                || rawTimestamp.equalsIgnoreCase("Không có dữ liệu")
                || rawTimestamp.equalsIgnoreCase("No data")) {
            int status = latestApiStatus.get();
            if (status >= 400) {
                Assert.fail(String.format(
                        "\n[System Failure]\n" +
                        " • Backend API : HTTP %d %s | Endpoint: %s | Response: %s\n" +
                        " • Frontend UI : Latest values shows '%s' (Cannot determine date range)",
                        status,
                        status == 403 ? "Forbidden" : "Error",
                        latestApiUrl.get(),
                        latestApiErrorBody.get().isBlank() ? "empty" : latestApiErrorBody.get(),
                        rawTimestamp
                ));
            } else {
                Assert.fail(String.format(
                        "[No Data Warning] Latest values shows '%s'. Station currently has no sensor records in database.",
                        rawTimestamp
                ));
            }
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm, dd/MM/yyyy");
        LocalDateTime latestTime;
        try {
            latestTime = LocalDateTime.parse(rawTimestamp, fmt);
        } catch (DateTimeParseException e) {
            verifyLatestObservationApiStatus();
            Assert.fail(String.format(
                    "[Data Format Error] Failed to parse timestamp '%s'. Expected format: 'HH:mm, dd/MM/yyyy'.",
                    rawTimestamp
            ));
            return;
        }

        LocalDate latestDate = latestTime.toLocalDate();
        LocalDate today = LocalDate.now();

        if (latestDate.isBefore(today)) {
            LocalDate endDate = latestDate.plusDays(1);
            LocalDate startDate = endDate.minusDays(14);

            setDatePickerValue(startDatePickerBtn, startDate, true, 12, 0, "AM");
            setDatePickerValue(endDatePickerBtn, endDate, true, 12, 0, "AM");
        } else {
            LocalDate startDate = today.minusDays(14);
            setDatePickerValue(startDatePickerBtn, startDate, false, -1, -1, null);
        }

        page.waitForTimeout(800);
    }


    // =========================================================================
    // KHU VỰC 4: GETTERS & VERIFICATIONS
    // =========================================================================

    public int getStationCount() {
        return stationCards.count();
    }

    public String getStationName(int index) {
        return stationCards.nth(index).locator("p").first().innerText().trim();
    }

    public String getLatestTimestamp() {
        if (latestTimestampChip.count() == 0 || !latestTimestampChip.isVisible()) {
            return "";
        }
        return latestTimestampChip.innerText().trim();
    }

    public boolean hasValidSensorData() {
        if (latestSensorRows.count() == 0) return false;
        String allText = latestValuesSection.innerText();
        return !allText.contains("NaN") && !allText.contains("null") && !allText.contains("undefined");
    }

    public String getFirstRowTimestamp() {
        return firstRowTimestamp.innerText().trim();
    }

    /** Kiểm tra bảng có dữ liệu thực (không hiển thị trạng thái Không có dữ liệu) */
    public boolean hasTableData() {
        return !noDataPlaceholder.isVisible() && dataTableRows.count() > 0;
    }

    public int getDataRowCount() {
        return dataTableRows.count();
    }

    public Locator getFirstStationCard() {
        return firstStationCard;
    }

    public Locator getLatestValuesSection() {
        return latestValuesSection;
    }

    public Locator getSensorChart() {
        return sensorChart;
    }

    public Locator getSensorDataTable() {
        return sensorDataTable;
    }

    public Locator getNoDataPlaceholder() {
        return noDataPlaceholder;
    }

    public Locator getExportExcelBtn() {
        return exportExcelBtn;
    }

    public Locator getToggleChartViewBtn() {
        return toggleChartViewBtn;
    }

    public Locator getToggleTableViewBtn() {
        return toggleTableViewBtn;
    }
}
