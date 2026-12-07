package io.github.iderqaoui.keycloak.emailotp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Properties;
import org.junit.jupiter.api.Test;

/** Message files: same keys in every language, valid message patterns (Keycloak formats them). */
class MessagesTest {

    private static Properties load(String language) throws IOException {
        String path = "/theme-resources/messages/messages_" + language + ".properties";
        try (InputStream in = MessagesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            Properties p = new Properties();
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return p;
        }
    }

    @Test
    void every_language_has_the_same_keys() throws IOException {
        assertEquals(load("en").keySet(), load("fr").keySet());
    }

    @Test
    void every_message_formats_without_losing_text() throws IOException {
        for (String language : new String[] {"en", "fr"}) {
            Properties p = load(language);
            for (String key : p.stringPropertyNames()) {
                String formatted = new MessageFormat(p.getProperty(key)).format(new Object[] {"X"});
                // A lone ASCII apostrophe would swallow the rest of the message
                assertFalse(p.getProperty(key).contains("'"), language + " " + key);
                assertFalse(formatted.isBlank(), language + " " + key);
            }
        }
    }

    @Test
    void text_formats_arguments() {
        Properties p = new Properties();
        p.setProperty("k", "Code for {0}: {1}");
        assertEquals("Code for Ann: 3", EmailOtpAuthenticator.text(p, "k", "Ann", 3));
        assertEquals("missing", EmailOtpAuthenticator.text(p, "missing"));
    }
}
