package iotlab.test.pages.ppm;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitUntilState;
import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.qameta.allure.model.Parameter;
import iotlab.test.base.BasePage;
import iotlab.test.utils.ConfigReader;

public class PpmLoginPage extends BasePage {

    private final Locator usernameInput = page.locator("#username");
    private final Locator passwordInput = page.locator("#password");
    private final Locator loginButton = page.locator("#kc_submit");

    public PpmLoginPage(Page page) {
        super(page);
    }

    @Step("Open PPM and redirect to login form")
    public PpmLoginPage open() {
        page.navigate(ConfigReader.get("PPM_BASE_URL"),
                new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
        usernameInput.waitFor(new Locator.WaitForOptions().setTimeout(30000));
        return this;
    }

    @Step("Login with account: {username}")
    public void login(String username,
                      @Param(mode = Parameter.Mode.MASKED) String password) {
        fill(usernameInput, username);
        fill(passwordInput, password);
        click(loginButton);
    }

    public Locator getUsernameInput() {
        return usernameInput;
    }

    public Locator getPasswordInput() {
        return passwordInput;
    }

    public Locator getLoginButton() {
        return loginButton;
    }
}

