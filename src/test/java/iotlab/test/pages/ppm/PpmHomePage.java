package iotlab.test.pages.ppm;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import iotlab.test.base.BasePage;

import java.util.regex.Pattern;

public class PpmHomePage extends BasePage {

    private final Locator userMenu = page.locator("#username-card");
    private final Locator accountMenu = page.locator("#account-menu");
    private final Locator logoutButton = accountMenu.getByRole(AriaRole.MENUITEM,
            new Locator.GetByRoleOptions().setName(Pattern.compile("logout|đăng xuất", Pattern.CASE_INSENSITIVE)));

    public PpmHomePage(Page page) {
        super(page);
    }

    public Locator getUserMenu() {
        return userMenu;
    }

    @Step("Log out")
    public void logout() {
        click(userMenu);
        click(logoutButton);
    }
}

