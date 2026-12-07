package io.github.iderqaoui.keycloak.emailotp;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** Rules of the one-time code, independent of Keycloak so they can be unit tested. */
final class EmailOtp {

    enum Verdict { VALID, WRONG, EXPIRED, EXHAUSTED }

    private EmailOtp() {
    }

    /** Random digits from a cryptographic generator, leading zeros included. */
    static String generate(SecureRandom random, int length) {
        StringBuilder code = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            code.append(random.nextInt(10));
        }
        return code.toString();
    }

    /**
     * Judges a code typed by the user.
     *
     * @param expected      the code that was sent, or {@code null} if none is pending
     * @param expiresAt     end of validity, in epoch seconds
     * @param failedBefore  wrong attempts already made
     * @param maxAttempts   wrong attempts allowed in total
     * @param typed         what the user typed; spaces are ignored
     * @param now           current time, in epoch seconds
     */
    static Verdict verify(String expected, long expiresAt, int failedBefore, int maxAttempts, String typed, long now) {
        if (failedBefore >= maxAttempts) {
            return Verdict.EXHAUSTED;
        }
        if (expected == null || now > expiresAt) {
            return Verdict.EXPIRED;
        }
        String clean = typed == null ? "" : typed.replaceAll("\\s", "");
        // Constant-time comparison: timing does not reveal how many leading digits are right
        if (MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), clean.getBytes(StandardCharsets.UTF_8))) {
            return Verdict.VALID;
        }
        return failedBefore + 1 >= maxAttempts ? Verdict.EXHAUSTED : Verdict.WRONG;
    }

    /** "j•••@example.org": enough for users to recognise their address without showing it in full. */
    static String mask(String email) {
        int at = email.indexOf('@');
        return at <= 1 ? email : email.charAt(0) + "•••" + email.substring(at);
    }

    static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
