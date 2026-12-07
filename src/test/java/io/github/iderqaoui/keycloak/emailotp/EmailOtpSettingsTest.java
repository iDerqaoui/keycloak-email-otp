package io.github.iderqaoui.keycloak.emailotp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class EmailOtpSettingsTest {

    @Test
    void uses_defaults_without_configuration() {
        EmailOtpSettings s = EmailOtpSettings.from(null, "My realm");
        assertEquals(new EmailOtpSettings("My realm", 6, 300, 5, 3), s);
        assertEquals(5, s.ttlMinutes());
    }

    @Test
    void reads_the_configuration() {
        EmailOtpSettings s = EmailOtpSettings.from(Map.of("appName", " Portal ", "length", "8", "ttlSeconds", "600",
                "maxAttempts", "3", "maxSends", "2"), "My realm");
        assertEquals(new EmailOtpSettings("Portal", 8, 600, 3, 2), s);
    }

    @Test
    void falls_back_or_clamps_invalid_values() {
        EmailOtpSettings s = EmailOtpSettings.from(Map.of("appName", " ", "length", "abc", "ttlSeconds", "5",
                "maxAttempts", "99", "maxSends", "0"), "My realm");
        assertEquals(new EmailOtpSettings("My realm", 6, 30, 10, 1), s);
    }
}
