package iotlab.test.tests.ppm.farmer;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import iotlab.test.tests.ppm.PpmLoginTestBase;
import iotlab.test.utils.PpmRole;

@Epic("PPM")
@Feature("Farmer")
@Story("Login")
public class PpmFarmerLoginTest extends PpmLoginTestBase {
    @Override
    protected PpmRole role() {
        return PpmRole.FARMER;
    }
}

