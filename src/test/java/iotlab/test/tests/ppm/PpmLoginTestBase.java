package iotlab.test.tests.ppm;

import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import iotlab.test.base.BaseTest;
import iotlab.test.pages.ppm.PpmHomePage;
import iotlab.test.pages.ppm.PpmLoginPage;
import iotlab.test.utils.ConfigReader;
import iotlab.test.utils.PpmRole;
import org.testng.annotations.Test;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Shared login scenarios for every PPM role. Subclasses only supply the role. */
public abstract class PpmLoginTestBase extends BaseTest {

    private static final Pattern KEYCLOAK_URL = Pattern.compile(".*/realms/.*");

    protected abstract PpmRole role();

    @Test(description = "Verify user logs in successfully with valid credentials")
    @Severity(SeverityLevel.CRITICAL)
    public void loginWithValidAccount() {
        new PpmLoginPage(page).open().login(role().username(), role().password());

        assertThat(page).not().hasURL(KEYCLOAK_URL);
        assertThat(new PpmHomePage(page).getUserMenu()).isVisible();
    }

    @Test(description = "Verify user remains on login form when entering wrong password")
    @Severity(SeverityLevel.NORMAL)
    public void loginWithWrongPassword() {
        PpmLoginPage loginPage = new PpmLoginPage(page).open();
        loginPage.login(role().username(), ConfigReader.get("INVALID_PASSWORD"));

        assertThat(page).hasURL(KEYCLOAK_URL);
        assertThat(loginPage.getUsernameInput()).isVisible();
        assertThat(loginPage.getLoginButton()).isVisible();
    }

    @Test(description = "Verify user cannot login with a non-existent username")
    @Severity(SeverityLevel.NORMAL)
    public void loginWithInvalidUsername() {
        PpmLoginPage loginPage = new PpmLoginPage(page).open();
        loginPage.login(ConfigReader.get("INVALID_USERNAME"), ConfigReader.get("INVALID_PASSWORD"));

        assertThat(page).hasURL(KEYCLOAK_URL);
        assertThat(loginPage.getUsernameInput()).isVisible();
        assertThat(loginPage.getLoginButton()).isVisible();
    }

    @Test(description = "Verify user cannot login with empty username and password")
    @Severity(SeverityLevel.MINOR)
    public void loginWithEmptyFields() {
        PpmLoginPage loginPage = new PpmLoginPage(page).open();
        loginPage.login("", "");

        assertThat(page).hasURL(KEYCLOAK_URL);
        assertThat(loginPage.getLoginButton()).isVisible();
    }

    @Test(description = "Verify user cannot login with a valid username and empty password")
    @Severity(SeverityLevel.MINOR)
    public void loginWithEmptyPassword() {
        PpmLoginPage loginPage = new PpmLoginPage(page).open();
        loginPage.login(role().username(), "");

        assertThat(page).hasURL(KEYCLOAK_URL);
        assertThat(loginPage.getLoginButton()).isVisible();
    }

    @Test(description = "Verify user is redirected to login form after logging out")
    @Severity(SeverityLevel.NORMAL)
    public void logout() {
        new PpmLoginPage(page).open().login(role().username(), role().password());
        new PpmHomePage(page).logout();

        assertThat(new PpmLoginPage(page).getLoginButton()).isVisible();
    }
}

