package iotlab.test.tests.ppm.domainadmin;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import iotlab.test.tests.ppm.PpmLoginTestBase;
import iotlab.test.utils.PpmRole;

@Epic("PPM")
@Feature("DomainAdmin")
@Story("Login")
public class PpmDomainAdminLoginTest extends PpmLoginTestBase {
    @Override
    protected PpmRole role() {
        return PpmRole.DOMAIN_ADMIN;
    }
}

