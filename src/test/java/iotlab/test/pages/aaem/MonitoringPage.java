package iotlab.test.pages.aaem;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;
import io.qameta.allure.Allure;
import io.qameta.allure.Step;
import iotlab.test.base.BasePage;
import org.testng.Assert;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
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
    private static final ThreadLocal<String> latestApiResponseBody = ThreadLocal.withInitial(() -> "");

    public static void setLatestApiInfo(int status, String url, String errorBody, String responseBody) {
        latestApiStatus.set(status);
        latestApiUrl.set(url);
        latestApiErrorBody.set(errorBody != null ? errorBody : "");
        latestApiResponseBody.set(responseBody != null ? responseBody : "");
    }

    public MonitoringPage(Page page) {
        super(page);

        page.onResponse(response -> {
            String url = response.url();
            if (url.contains("latest")) {
                int status = response.status();
                String errorBody = "";
                String responseBody = "";
                try {
                    String text = response.text();
                    if (status >= 400) {
                        errorBody = text;
                    } else if (status >= 200 && status < 300) {
                        responseBody = text;
                    }
                } catch (Exception ignored) {}
                setLatestApiInfo(status, url, errorBody, responseBody);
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

    @Step("Switch to data chart view")
    public void switchToChartView() {
        click(toggleChartViewBtn);
        sensorChart.or(noDataPlaceholder).first().waitFor();
    }

    @Step("Switch to data table view")
    public void switchToTableView() {
        click(toggleTableViewBtn);
        sensorDataTable.or(noDataPlaceholder).first().waitFor();
    }

    @Step("Export to Excel file & wait for downloading")
    public Download clickExportExcel() {
        exportExcelBtn.waitFor();
        return page.waitForDownload(() -> click(exportExcelBtn));
    }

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
        throw new RuntimeException("Cannot direct to month: " + targetMonth);
    }

    private void setDatePickerValue(Locator pickerBtn, LocalDate date) {
        pickerBtn.click();
        calendarPopup.waitFor();

        navigateCalendarToMonth(YearMonth.from(date));

        calendarPopup.locator("button[role='gridcell']:not(.Mui-disabled):not([disabled]), button.MuiPickersDay-root:not(.Mui-disabled):not([disabled])")
                .filter(new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*" + date.getDayOfMonth() + "\\s*$")))
                .first()
                .click();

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

    private LocalDateTime parseLatestTimestamp() {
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
        try {
            return LocalDateTime.parse(rawTimestamp, fmt);
        } catch (DateTimeParseException e) {
            verifyLatestObservationApiStatus();
            Assert.fail(String.format(
                    "[Data Format Error] Failed to parse timestamp '%s'. Expected format: 'HH:mm, dd/MM/yyyy'.",
                    rawTimestamp
            ));
            return null;
        }
    }

    @Step("Pick start date that back 1 day from current")
    public void selectStartDateMinusOneDay() {
        LocalDateTime latestTime = parseLatestTimestamp();
        if (latestTime == null) return;
        LocalDate targetStartDate = latestTime.toLocalDate().minusDays(2);
        setDatePickerValue(startDatePickerBtn, targetStartDate);
        page.waitForTimeout(800);
    }

    @Step("So khớp dữ liệu API /latest với khối Giá trị mới nhất trên UI")
    public void verifyLatestDataMatchesApi() {
        String rawJson = latestApiResponseBody.get();
        Assert.assertFalse(rawJson == null || rawJson.isBlank(),
                "Cannot get response body from API /latest");

        JsonArray items = JsonParser.parseString(rawJson).getAsJsonArray();
        Assert.assertTrue(items.size() > 0, "API /latest returned empty array");

        int uiRowCount = latestSensorRows.count();
        Assert.assertEquals(uiRowCount, items.size(),
                String.format("Number of sensor displayed on UI (%d) did not match API /latest (%d)", uiRowCount, items.size()));

        DateTimeFormatter uiTimeFmt = DateTimeFormatter.ofPattern("HH:mm, dd/MM/yyyy")
                .withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
        String uiTimestamp = getLatestTimestamp();
        boolean timestampMatched = false;

        List<BigDecimal> uiNumbers = new ArrayList<>();
        Pattern numPattern = Pattern.compile("-?\\d+(\\.\\d+)?");
        for (int i = 0; i < uiRowCount; i++) {
            String rowText = latestSensorRows.nth(i).innerText().trim();
            Matcher m = numPattern.matcher(rowText);
            Assert.assertTrue(m.find(), "Cannot see data at row " + i + ": " + rowText);
            uiNumbers.add(new BigDecimal(m.group()));
        }

        for (int i = 0; i < items.size(); i++) {
            JsonObject obj = items.get(i).getAsJsonObject();
            String apiResult = obj.get("result").getAsString();
            String apiTimeRaw = obj.get("resultTime").getAsString().replace("[UTC]", "");

            String formattedApiTime = uiTimeFmt.format(Instant.parse(apiTimeRaw));
            if (formattedApiTime.equals(uiTimestamp)) {
                timestampMatched = true;
            }

            Matcher apiMatcher = numPattern.matcher(apiResult);
            Assert.assertTrue(apiMatcher.find(), "Cannot find out number value in API result: " + apiResult);
            BigDecimal apiVal = new BigDecimal(apiMatcher.group());
            BigDecimal uiVal = uiNumbers.get(i);

            Assert.assertEquals(uiVal.compareTo(apiVal), 0,
                    String.format("Sensor values at row %d are not match: UI=%s, API=%s", i, uiVal, apiVal));
        }

        Assert.assertTrue(timestampMatched,
                String.format("UI timestamp '%s' is not match to any resultTime from API /latest", uiTimestamp));
    }

    // 4: GETTERS & VERIFICATIONS
    public int getStationCount() {
        return stationCards.count();
    }

    public String getStationName(int index) {
        return stationCards.nth(index).locator("p").first().innerText().trim();
    }

    public String getLatestTimestamp() {
        try {
            latestTimestampChip.waitFor(new Locator.WaitForOptions().setTimeout(10000));
            return latestTimestampChip.innerText().trim();
        } catch (Exception e) {
            return "";
        }
    }

    public boolean hasValidSensorData() {
        if (latestSensorRows.count() == 0) return false;
        String allText = latestValuesSection.innerText();
        return !allText.contains("NaN") && !allText.contains("null") && !allText.contains("undefined");
    }

    public String getFirstRowTimestamp() {
        return firstRowTimestamp.innerText().trim();
    }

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
