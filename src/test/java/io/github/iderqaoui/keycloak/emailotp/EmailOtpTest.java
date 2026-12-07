package io.github.iderqaoui.keycloak.emailotp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.security.SecureRandom;
import org.junit.jupiter.api.Test;

class EmailOtpTest {

    private static final long NOW = 1_000_000L;
    private static final long EXPIRES = NOW + 300;
    private static final int MAX = 5;

    @Test
    void generates_the_requested_number_of_digits() {
        SecureRandom random = new SecureRandom();
        for (int i = 0; i < 200; i++) {
            assertTrue(EmailOtp.generate(random, 6).matches("[0-9]{6}"));
            assertTrue(EmailOtp.generate(random, 8).matches("[0-9]{8}"));
        }
    }

    @Test
    void accepts_the_right_code_even_with_spaces() {
        assertEquals(EmailOtp.Verdict.VALID, EmailOtp.verify("042917", EXPIRES, 0, MAX, "042917", NOW));
        assertEquals(EmailOtp.Verdict.VALID, EmailOtp.verify("042917", EXPIRES, 0, MAX, " 042 917 ", NOW));
    }

    @Test
    void refuses_a_wrong_code_until_attempts_run_out() {
        assertEquals(EmailOtp.Verdict.WRONG, EmailOtp.verify("042917", EXPIRES, 0, MAX, "111111", NOW));
        assertEquals(EmailOtp.Verdict.WRONG, EmailOtp.verify("042917", EXPIRES, 0, MAX, null, NOW));
        assertEquals(EmailOtp.Verdict.EXHAUSTED, EmailOtp.verify("042917", EXPIRES, MAX - 1, MAX, "111111", NOW));
        // Once exhausted, even the right code is refused
        assertEquals(EmailOtp.Verdict.EXHAUSTED, EmailOtp.verify("042917", EXPIRES, MAX, MAX, "042917", NOW));
    }

    @Test
    void refuses_an_expired_or_missing_code() {
        assertEquals(EmailOtp.Verdict.EXPIRED, EmailOtp.verify("042917", EXPIRES, 0, MAX, "042917", EXPIRES + 1));
        assertEquals(EmailOtp.Verdict.EXPIRED, EmailOtp.verify(null, EXPIRES, 0, MAX, "042917", NOW));
    }

    @Test
    void masks_the_address_and_escapes_html() {
        assertEquals("j•••@example.org", EmailOtp.mask("jane@example.org"));
        assertEquals("j@example.org", EmailOtp.mask("j@example.org"));
        assertEquals("&lt;b&gt;&quot;A&amp;B&quot;&lt;/b&gt;", EmailOtp.escapeHtml("<b>\"A&B\"</b>"));
    }
}
