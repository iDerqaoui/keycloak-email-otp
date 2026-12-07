package io.github.iderqaoui.keycloak.emailotp;

import java.util.Map;

/**
 * Settings of the authenticator, read from its configuration in the admin console. Every setting is optional:
 * missing or invalid values fall back to the defaults, and values are kept within safe bounds.
 */
record EmailOtpSettings(String appName, int length, int ttlSeconds, int maxAttempts, int maxSends) {

    static final String APP_NAME = "appName";
    static final String LENGTH = "length";
    static final String TTL = "ttlSeconds";
    static final String MAX_ATTEMPTS = "maxAttempts";
    static final String MAX_SENDS = "maxSends";

    static final int DEFAULT_LENGTH = 6;
    static final int DEFAULT_TTL = 300;
    static final int DEFAULT_MAX_ATTEMPTS = 5;
    static final int DEFAULT_MAX_SENDS = 3;

    /**
     * @param config          the authenticator configuration, or {@code null} when none is set
     * @param defaultAppName  name used in the email when {@code appName} is not set (the realm display name)
     */
    static EmailOtpSettings from(Map<String, String> config, String defaultAppName) {
        Map<String, String> c = config == null ? Map.of() : config;
        String name = c.get(APP_NAME);
        return new EmailOtpSettings(
                name == null || name.isBlank() ? defaultAppName : name.trim(),
                bounded(c.get(LENGTH), DEFAULT_LENGTH, 4, 10),
                bounded(c.get(TTL), DEFAULT_TTL, 30, 3600),
                bounded(c.get(MAX_ATTEMPTS), DEFAULT_MAX_ATTEMPTS, 1, 10),
                bounded(c.get(MAX_SENDS), DEFAULT_MAX_SENDS, 1, 10));
    }

    int ttlMinutes() {
        return Math.max(1, ttlSeconds / 60);
    }

    private static int bounded(String value, int fallback, int min, int max) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Math.min(max, Math.max(min, Integer.parseInt(value.trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
