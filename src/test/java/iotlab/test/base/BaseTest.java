package iotlab.test.base;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import io.qameta.allure.Allure;
import org.testng.IHookCallBack;
import org.testng.IHookable;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import iotlab.test.utils.ConfigReader;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

public class BaseTest implements IHookable {
    protected Playwright playwright;
    protected Browser browser;
    protected BrowserContext context;
    protected Page page;

    @BeforeMethod
    public void launchBrowser() {
        Map<String, String> env = new HashMap<>(System.getenv());

        if (System.getenv("CI") == null) {
            env.put("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1");
        }

        playwright = Playwright.create(new Playwright.CreateOptions().setEnv(env));

        boolean isHeadless = ConfigReader.getBoolean("HEADLESS", true);

        BrowserType.LaunchOptions options = new BrowserType.LaunchOptions()
                .setHeadless(isHeadless)
                .setSlowMo(ConfigReader.getInt("SLOW_MO_MS"))
                .setArgs(java.util.List.of(
                        "--disable-features=HttpsUpgrades,HttpsFirstBalancedModeAutoEnable,HttpsFirstMode",
                        "--ignore-certificate-errors",
                        "--unsafely-treat-insecure-origin-as-secure=http://qtmt.iotlab.net.vn"
                ));

        if (System.getenv("CI") == null) {
            options.setChannel("chrome");
        }

        browser = playwright.chromium().launch(options);
        Browser.NewContextOptions contextOptions = new Browser.NewContextOptions()
                .setViewportSize(1440, 900)
                .setLocale("vi-VN")
                .setTimezoneId("Asia/Ho_Chi_Minh")
                .setIgnoreHTTPSErrors(true)
                .setPermissions(java.util.List.of("geolocation"))
                .setGeolocation(10.033306, 105.783306);
        context = browser.newContext(contextOptions);
        context.addInitScript("try { window.localStorage.setItem('i18nextLng', 'vn'); } catch (e) {}");
        page = context.newPage();
        page.setDefaultTimeout(ConfigReader.getInt("TIMEOUT_MS"));
    }

    @Override
    public void run(IHookCallBack callBack, ITestResult testResult) {
        callBack.runTestMethod(testResult);
        if (testResult.getThrowable() != null && page != null) {
            byte[] screenshot = page.screenshot(new Page.ScreenshotOptions().setFullPage(true));
            Allure.attachment("Failure Screenshot", new ByteArrayInputStream(screenshot));
        }
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        try {
            if (browser != null) browser.close();
        } catch (RuntimeException ignored) {
            // browser/connection already closed (e.g. setup failed) - nothing to clean up
        } finally {
            browser = null;
            try {
                if (playwright != null) playwright.close();
            } catch (RuntimeException ignored) {
            } finally {
                playwright = null;
                context = null;
                page = null;
            }
        }
    }
}
