package iotlab.test.utils;

/** Roles of the PPM (Production Process Management) module. Config keys: PPM_<ROLE>_USERNAME / _PASSWORD. */
public enum PpmRole {
    DOMAIN_ADMIN("PPM_DOMAIN_ADMIN"),
    EXPERT("PPM_EXPERT"),
    FARMER("PPM_FARMER");

    private final String prefix;

    PpmRole(String prefix) {
        this.prefix = prefix;
    }

    public String username() {
        return ConfigReader.get(prefix + "_USERNAME");
    }

    public String password() {
        return ConfigReader.get(prefix + "_PASSWORD");
    }
}

