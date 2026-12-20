package iotlab.test.tests.ppm.expert;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import iotlab.test.tests.ppm.PpmLoginTestBase;
import iotlab.test.utils.PpmRole;

@Epic("PPM")
@Feature("Expert")
@Story("Login")
public class PpmExpertLoginTest extends PpmLoginTestBase {
    @Override
    protected PpmRole role() {
        return PpmRole.EXPERT;
    }
}

