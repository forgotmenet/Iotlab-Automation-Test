package iotlab.test.pages.aaem;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.qameta.allure.Step;
import iotlab.test.base.BasePage;
import org.testng.Assert;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Pattern;

public class MonitoringPage extends BasePage {

    // =========================================================================
    // KHU VỰC 1: LOCATORS (ĐÃ CHUẨN HÓA & KHÔNG SET CỨNG)
    // =========================================================================

    // --- 1.1. Menu điều hướng Sidebar trái ---
    private final Locator sidebarToggleBtn = page.locator(".MuiAvatar-root").first();
    private final Locator monitoringSidebarBtn = page.getByRole(AriaRole.BUTTON,
            new Page.GetByRoleOptions().setName(Pattern.compile("quan trắc|monitoring", Pattern.CASE_INSENSITIVE)));

    // --- 1.2. Khối Carousel & Phân trang trạm (Nửa trên) ---
    private final Locator stationCarouselCard = page.locator(".carousel-item.active")
            .or(page.locator(".carousel-item:visible"))
            .first();
    private final Locator stationNameTitle = stationCarouselCard.locator("h2");
    private final Locator latestTimestampText = stationCarouselCard.locator("p.MuiTypography-body2").first();
    private final Locator sensorDataGrid = stationCarouselCard.locator(".MuiBox-root").first();
    private final Locator sensorItemRows = sensorDataGrid.locator("div, p, span")
            .filter(new Locator.FilterOptions().setHasText(Pattern.compile("\\d+(\\.\\d+)?\\s*[a-zA-Z°%]+")));

    private final Locator carouselPagination = page.locator("nav.MuiPagination-root");
    private final Locator carouselPrevBtn = carouselPagination.locator("button[aria-label*='previous'], button:has-text('<')");
    private final Locator carouselNextBtn = carouselPagination.locator("button[aria-label*='next'], button:has-text('>')");
    private final Locator activeCarouselPageBtn = carouselPagination.locator("button.Mui-selected, button[aria-current='true']");

    // --- 1.3. Khối Bộ lọc & Chuyển đổi trạng thái (Nửa dưới) ---
    private final Locator stationDropdown = page.getByRole(AriaRole.COMBOBOX).first();
    private final Locator startDatePickerBtn = page.locator("button[aria-label^='Choose date']").first();
    private final Locator endDatePickerBtn = page.locator("button[aria-label^='Choose date']").nth(1);

    private final Locator toggleChartViewBtn = page.getByRole(AriaRole.BUTTON,
            new Page.GetByRoleOptions().setName(Pattern.compile("dạng biểu đồ|chart view", Pattern.CASE_INSENSITIVE)));
    private final Locator toggleTableViewBtn = page.getByRole(AriaRole.BUTTON,
            new Page.GetByRoleOptions().setName(Pattern.compile("dạng bảng|table view", Pattern.CASE_INSENSITIVE)));

    // --- 1.4. Khối Vùng hiển thị Dữ liệu & Xuất Báo cáo ---
    private final Locator sensorChart = page.locator(".highcharts-container, svg.highcharts-root").first();
    private final Locator sensorDataTable = page.locator("table.MuiTable-root, table").first();
    private final Locator firstRowOfDataTable = sensorDataTable.locator("tbody tr").first();
    private final Locator firstRowTimestamp = firstRowOfDataTable.locator("td").first();
    private final Locator exportExcelBtn = page.getByRole(AriaRole.BUTTON,
            new Page.GetByRoleOptions().setName(Pattern.compile("xuất excel|export excel", Pattern.CASE_INSENSITIVE)));

    // --- 1.5. Date Input Fields (cách trực tiếp — đơn giản hơn calendar popup) ---
    // Xác nhận từ F12: input nhận text "DD/MM/YYYY HH:mm" (24h), placeholder="DD/MM/YYYY hh:mm"
    // Đây là cách ưu tiên để set ngày: fill() trực tiếp vào input, không cần mở calendar popup
    private final Locator startDateInput = page.locator("input[placeholder='DD/MM/YYYY hh:mm']").first();
    private final Locator endDateInput   = page.locator("input[placeholder='DD/MM/YYYY hh:mm']").nth(1);

    // --- 1.6. Calendar Popup (giữ lại làm backup nếu input approach không hoạt động) ---
    private final Locator calendarPopup = page.locator("[role='dialog']")
            .or(page.locator(".MuiPickersPopper-root"))
            .or(page.locator("[data-popper-placement]"))
            .first();

    // Label tháng/năm trong calendar popup
    // Xác nhận từ F12: <div class="MuiPickersCalendarHeader-label css-...">November 2026</div>
    // Click vào div này để chọn năm; điều hướng tháng dùng prevMonthBtn / nextMonthBtn
    private final Locator calendarMonthYearLabel = calendarPopup.locator(".MuiPickersCalendarHeader-label").first();

    // Nút điều hướng tháng (Previous / Next) — aria-label tĩnh của MUI
    private final Locator prevMonthBtn = calendarPopup.getByRole(AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(Pattern.compile("Previous month|Tháng trước", Pattern.CASE_INSENSITIVE))).first();
    private final Locator nextMonthBtn = calendarPopup.getByRole(AriaRole.BUTTON,
            new Locator.GetByRoleOptions().setName(Pattern.compile("Next month|Tháng sau", Pattern.CASE_INSENSITIVE))).first();

    // --- 1.7. Trạng thái dữ liệu trong bảng ---
    // Ảnh "Không có dữ liệu" xuất hiện khi bảng trống
    private final Locator noDataImage = page.locator("img[src*='no-data']");
    // Rows thực sự có dữ liệu (lọc bỏ row chứa ảnh no-data)
    private final Locator dataTableRows = sensorDataTable.locator("tbody tr")
            .filter(new Locator.FilterOptions()
                    .setHasNot(page.locator("img[src*='no-data']")));


    // =========================================================================
    // KHU VỰC: THEO DÕI PHẢN HỒI NETWORK API BACKEND
    // =========================================================================
    private int latestApiStatus = 0;
    private String latestApiUrl = "";
    private String latestApiErrorBody = "";

    // =========================================================================
    // KHU VỰC 2: CONSTRUCTOR
    // =========================================================================
    public MonitoringPage(Page page) {
        super(page);

        // Lắng nghe API ngầm cho MỌI ROLE khi thao tác trang quan trắc
        page.onResponse(response -> {
            if (response.url().contains("/observation/latest")) {
                this.latestApiStatus = response.status();
                this.latestApiUrl = response.url();
                if (response.status() >= 400) {
                    try {
                        this.latestApiErrorBody = response.text();
                    } catch (Exception ignored) {}
                }
            }
        });
    }

    /**
     * Khẳng định tính đúng đắn của API dữ liệu cảm biến mới nhất (/observation/latest).
     * Dùng chung cho cả DomainAdmin lẫn Farmer.
     */
    @Step("Kiểm tra tính khả dụng của API dữ liệu cảm biến mới nhất [latest]")
    public void verifyLatestObservationApiStatus() {
        if (latestApiStatus == 403) {
            Assert.fail(String.format(
                    "LỖI PHÂN QUYỀN BACKEND: API [%s] trả về HTTP 403 Forbidden. " +
                    "Tài khoản hiện tại không có quyền truy cập dữ liệu quan trắc mới nhất! Phản hồi: %s",
                    latestApiUrl, latestApiErrorBody));
        } else if (latestApiStatus >= 400) {
            Assert.fail(String.format(
                    "LỖI BACKEND API: API [%s] trả về mã lỗi HTTP %d. Phản hồi: %s",
                    latestApiUrl, latestApiStatus, latestApiErrorBody));
        }
    }


    // =========================================================================
    // KHU VỰC 3: ACTIONS & NAVIGATION
    // =========================================================================

    @Step("Mở trang Quan trắc từ thanh điều hướng bên (Sidebar)")
    public MonitoringPage open() {
        if (sidebarToggleBtn.isVisible() && !monitoringSidebarBtn.isVisible()) {
            click(sidebarToggleBtn);
        }
        click(monitoringSidebarBtn);
        stationCarouselCard.waitFor();
        return this;
    }

    @Step("Chuyển xem trạm tại trang số: {pageNumber}")
    public void clickCarouselPage(int pageNumber) {
        carouselPagination.locator(String.format("button:has-text('%d')", pageNumber)).click();
        page.waitForTimeout(600);
    }

    @Step("Bấm nút Next (>) chuyển sang trạm tiếp theo")
    public void clickNextStation() {
        click(carouselNextBtn);
        page.waitForTimeout(600);
    }

    @Step("Bấm nút Previous (<) quay về trạm trước đó")
    public void clickPrevStation() {
        click(carouselPrevBtn);
        page.waitForTimeout(600);
    }

    @Step("Chọn trạm trong bộ lọc: {stationName}")
    public void selectStationInFilter(String stationName) {
        click(stationDropdown);
        page.getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName(stationName)).click();
    }

    @Step("Chuyển sang chế độ xem 'Dạng biểu đồ'")
    public void switchToChartView() {
        click(toggleChartViewBtn);
        sensorChart.waitFor();
    }

    @Step("Chuyển sang chế độ xem 'Dạng bảng'")
    public void switchToTableView() {
        click(toggleTableViewBtn);
        sensorDataTable.waitFor();
    }

    @Step("Bấm nút Xuất Excel và chờ tải file về máy")
    public Download clickExportExcel() {
        return page.waitForDownload(() -> {
            click(exportExcelBtn);
        });
    }

    // ---- 3-Internal: Calendar UI Helpers (private) --------------------------

    /**
     * Điều hướng calendar popup đến đúng tháng/năm của targetMonth.
     * Đọc label ".MuiPickersCalendarHeader-label", click prev/next cho đến khi khớp.
     */
    private void navigateCalendarToMonth(YearMonth targetMonth) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
        int maxAttempts = 24; // tối đa 2 năm — quá đây là lỗi logic

        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            String headerText = calendarMonthYearLabel.innerText().trim();
            YearMonth current = YearMonth.parse(headerText, fmt);
            if (current.equals(targetMonth)) {
                page.waitForTimeout(300); // Chờ hiệu ứng slide hoàn tất trước khi thao tác ngày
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

    /**
     * Thao tác đầy đủ cho một date picker qua Calendar UI:
     *   1. Mở popup
     *   2. Điều hướng tháng
     *   3. Click ngày
     *   4. (Tùy chọn) Chọn giờ/phút/AM-PM từ scroll list
     *   5. Bấm OK nếu popup chưa tự đóng
     *
     * @param pickerBtn  startDatePickerBtn hoặc endDatePickerBtn
     * @param date       Ngày cần chọn
     * @param setTime    true = đổi giờ; false = chỉ đổi ngày, giữ nguyên giờ (click OK)
     * @param hour12     Giờ theo 12h format (12 = midnight/noon). Bỏ qua khi setTime=false.
     * @param minute     Phút — bội số của 5 (0,5,10...). Bỏ qua khi setTime=false.
     * @param amPm       "AM" hoặc "PM". Bỏ qua khi setTime=false.
     */
    private void setDatePickerValue(Locator pickerBtn, LocalDate date,
                                    boolean setTime, int hour12, int minute, String amPm) {
        pickerBtn.click();
        calendarPopup.waitFor();

        navigateCalendarToMonth(YearMonth.from(date));

        // Click ngày trên calendar grid: chọn button active/enabled, bỏ qua ngày disabled từ tháng khác
        calendarPopup.locator("button[role='gridcell']:not(.Mui-disabled):not([disabled]), button.MuiPickersDay-root:not(.Mui-disabled):not([disabled])")
                .filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + date.getDayOfMonth() + "\\s*$")))
                .first()
                .click();

        if (setTime) {
            // Chọn giờ từ scroll list (role=option, e.g. "12 hours")
            calendarPopup.getByRole(AriaRole.OPTION,
                    new Locator.GetByRoleOptions().setName(Pattern.compile("^" + hour12 + "(\\s*(hours|giờ))?$", Pattern.CASE_INSENSITIVE)))
                    .first().click();

            // Chọn phút (exact=true tránh "0 minutes" match "10 minutes", "20 minutes"...)
            calendarPopup.getByRole(AriaRole.OPTION,
                    new Locator.GetByRoleOptions()
                            .setName(Pattern.compile("^" + minute + "(\\s*(minutes|phút))?$", Pattern.CASE_INSENSITIVE)))
                    .first().click();

            // Chọn AM/PM — MUI tự động đóng popup ngay sau khi chọn AM/PM
            calendarPopup.getByRole(AriaRole.OPTION,
                    new Locator.GetByRoleOptions().setName(amPm))
                    .first().click();

            // Chờ popup tự đóng hoàn tất khỏi DOM
            try {
                calendarPopup.waitFor(new Locator.WaitForOptions()
                        .setState(WaitForSelectorState.HIDDEN)
                        .setTimeout(2000));
            } catch (Exception ignored) {}

        } else {
            // Trường hợp setTime = false: Chỉ chọn ngày, popup không tự đóng -> cần bấm OK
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

    /**
     * Tự động tính toán và set khoảng ngày lịch sử dựa trên dữ liệu mới nhất
     * hiển thị trong carousel. Gọi trước khi verify bảng/biểu đồ có dữ liệu.
     *
     * Logic:
     *   Case 1 — dữ liệu KHÔNG phải hôm nay:
     *     endDate   = latestDate + 1 ngày, giờ 12:00 AM  (= hour12=12, minute=0, AM)
     *     startDate = endDate - 14 ngày,   giờ 12:00 AM
     *     → Không cần convert 24h/12h vì 12:00 AM = luôn chọn hour=12, AM trên UI
     *   Case 2 — dữ liệu LÀ hôm nay:
     *     startDate = today - 14 ngày, GIỮ NGUYÊN giờ mặc định (setTime=false → chỉ click OK)
     *     endDate   = KHÔNG THAY ĐỔI
     *     → Không đụng đến giờ nên không cần biết 12h hay 24h
     *
     * Throws SkipException nếu API data bị lỗi (timestamp rỗng hoặc không parse được).
     */
    @Step("Thiết lập khoảng ngày lịch sử dựa trên dữ liệu mới nhất từ carousel")
    public void setHistoryDateRange() {
        String rawTimestamp = getLatestTimestamp();

        // 1. Nếu UI hiển thị 'Không có dữ liệu' hoặc timestamp rỗng:
        if (rawTimestamp == null || rawTimestamp.isBlank() || rawTimestamp.equalsIgnoreCase("Không có dữ liệu")) {
            // Kiểm tra xem có phải do API latest bị lỗi (403, 500) hay không
            verifyLatestObservationApiStatus();

            // Nếu API 200 OK nhưng thực sự trạm chưa có dữ liệu trong DB -> Báo FAILED rõ ràng
            Assert.fail("KHÔNG CÓ DỮ LIỆU: Mốc thời gian trên carousel hiển thị '" + rawTimestamp + 
                    "'. Không thể thiết lập khoảng ngày lịch sử.");
        }

        // 2. Parse thời gian: Nếu sai định dạng hoặc lỗi phát sinh
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm, dd/MM/yyyy");
        LocalDateTime latestTime;
        try {
            latestTime = LocalDateTime.parse(rawTimestamp, fmt);
        } catch (DateTimeParseException e) {
            verifyLatestObservationApiStatus();
            Assert.fail("LỖI ĐỊNH DẠNG DỮ LIỆU: Không parse được timestamp '" + rawTimestamp + 
                    "'. Định dạng kỳ vọng: 'HH:mm, dd/MM/yyyy'.");
            return;
        }

        LocalDate latestDate = latestTime.toLocalDate();
        LocalDate today = LocalDate.now();

        if (latestDate.isBefore(today)) {
            // ── CASE 1: Dữ liệu không phải hôm nay ──────────────────────────
            // VD: latestDate=29/10 → endDate=30/10 12:00AM, startDate=16/10 12:00AM
            // Trên UI: hour12=12, minute=0, amPm="AM" → không cần convert 12h/24h
            LocalDate endDate   = latestDate.plusDays(1);
            LocalDate startDate = endDate.minusDays(14);

            setDatePickerValue(startDatePickerBtn, startDate, true,  12, 0, "AM");
            setDatePickerValue(endDatePickerBtn,   endDate,   true,  12, 0, "AM");

        } else {
            // ── CASE 2: Dữ liệu là hôm nay ───────────────────────────────────
            // VD: today=01/11 → startDate=18/10, giữ nguyên giờ (setTime=false)
            // Không đụng đến giờ → không có vấn đề 12h/24h
            LocalDate startDate = today.minusDays(14);
            setDatePickerValue(startDatePickerBtn, startDate, false, -1, -1, null);
            // endDate: KHÔNG SET — UI giữ nguyên mặc định
        }

        page.waitForTimeout(800); // Chờ bảng reload sau khi đổi filter
    }


    // =========================================================================
    // KHU VỰC 4: GETTERS & VERIFICATIONS
    // =========================================================================

    public String getCurrentStationName() {
        return stationNameTitle.innerText().trim();
    }

    public String getLatestTimestamp() {
        return latestTimestampText.innerText().trim();
    }

    public boolean hasValidSensorData() {
        if (sensorItemRows.count() == 0) return false;
        String allText = sensorDataGrid.innerText();
        return !allText.contains("NaN") && !allText.contains("null") && !allText.contains("undefined");
    }

    public String getSensorValue(String sensorName) {
        return sensorDataGrid.locator(String.format("text=%s", sensorName))
                .locator("..")
                .innerText()
                .trim();
    }

    public String getFirstRowTimestamp() {
        return firstRowTimestamp.innerText().trim();
    }

    /** Kiểm tra bảng có dữ liệu thực (không phải ảnh "Không có dữ liệu") */
    public boolean hasTableData() {
        return noDataImage.count() == 0 && dataTableRows.count() > 0;
    }

    /** Số dòng dữ liệu thực trong bảng (loại trừ row placeholder no-data) */
    public int getDataRowCount() {
        return dataTableRows.count();
    }

    /** Số trang trong carousel pagination (0 = pagination không hiển thị) */
    public int getCarouselPageCount() {
        if (!carouselPagination.isVisible()) return 1;
        return carouselPagination.locator("button[aria-label*='page']").count();
    }

    public Locator getStationCarouselCard() {
        return stationCarouselCard;
    }

    public Locator getStationNameTitle() {
        return stationNameTitle;
    }

    public Locator getActiveCarouselPageBtn() {
        return activeCarouselPageBtn;
    }

    public Locator getSensorChart() {
        return sensorChart;
    }

    public Locator getSensorDataTable() {
        return sensorDataTable;
    }

    public Locator getNoDataImage() {
        return noDataImage;
    }

    public Locator getDataTableRows() {
        return dataTableRows;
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

    public Locator getStartDatePickerBtn() {
        return startDatePickerBtn;
    }

    public Locator getEndDatePickerBtn() {
        return endDatePickerBtn;
    }
}
