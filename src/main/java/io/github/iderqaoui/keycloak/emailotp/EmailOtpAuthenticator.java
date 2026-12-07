package io.github.iderqaoui.keycloak.emailotp;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import java.io.IOException;
import java.security.SecureRandom;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.Properties;
import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import org.keycloak.email.EmailException;
import org.keycloak.email.EmailSenderProvider;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.sessions.AuthenticationSessionModel;
import org.keycloak.theme.Theme;

/**
 * Second sign-in step: after the password, a numeric code is sent to the email address of the account and the user
 * types it in. The code stays on the server, in the authentication session, and is never logged.
 */
public class EmailOtpAuthenticator implements Authenticator {

    static final String FORM = "email-otp-form.ftl";
    private static final Logger LOG = Logger.getLogger(EmailOtpAuthenticator.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final String NOTE_CODE = "email-otp.code";
    private static final String NOTE_EXPIRES = "email-otp.expires";
    private static final String NOTE_FAILED = "email-otp.failed";
    private static final String NOTE_SENDS = "email-otp.sends";

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        UserModel user = context.getUser();
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            LOG.warnf("Email OTP: account %s has no email address", user.getUsername());
            context.failure(AuthenticationFlowError.INVALID_USER, errorPage(context, "emailOtpNoEmail"));
            return;
        }
        EmailOtpSettings settings = settings(context);
        if (!send(context, settings)) {
            context.failure(AuthenticationFlowError.INTERNAL_ERROR, errorPage(context, "emailOtpSendFailed"));
            return;
        }
        context.challenge(form(context, settings).setInfo("emailOtpSent", EmailOtp.mask(user.getEmail())).createForm(FORM));
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        EmailOtpSettings settings = settings(context);
        MultivaluedMap<String, String> params = context.getHttpRequest().getDecodedFormParameters();
        AuthenticationSessionModel session = context.getAuthenticationSession();
        if (params.containsKey("resend")) {
            if (number(session, NOTE_SENDS) >= settings.maxSends()) {
                context.challenge(form(context, settings).setError("emailOtpTooManySends").createForm(FORM));
            } else if (send(context, settings)) {
                context.challenge(form(context, settings)
                        .setInfo("emailOtpResent", EmailOtp.mask(context.getUser().getEmail())).createForm(FORM));
            } else {
                context.challenge(form(context, settings).setError("emailOtpSendFailed").createForm(FORM));
            }
            return;
        }
        int failed = number(session, NOTE_FAILED);
        long expires = Long.parseLong(note(session, NOTE_EXPIRES, "0"));
        EmailOtp.Verdict verdict = EmailOtp.verify(session.getAuthNote(NOTE_CODE), expires, failed,
                settings.maxAttempts(), params.getFirst("code"), System.currentTimeMillis() / 1000);
        switch (verdict) {
            case VALID -> {
                clear(session);
                context.success();
            }
            case WRONG -> {
                session.setAuthNote(NOTE_FAILED, String.valueOf(failed + 1));
                context.failureChallenge(AuthenticationFlowError.INVALID_CREDENTIALS, form(context, settings)
                        .setError("emailOtpWrongCode", settings.maxAttempts() - failed - 1).createForm(FORM));
            }
            case EXPIRED -> context.failureChallenge(AuthenticationFlowError.EXPIRED_CODE,
                    form(context, settings).setError("emailOtpExpired").createForm(FORM));
            case EXHAUSTED -> {
                clear(session);
                context.failure(AuthenticationFlowError.INVALID_CREDENTIALS, errorPage(context, "emailOtpTooManyAttempts"));
            }
        }
    }

    /** Draws a new code, emails it and resets the attempts; false if the email could not be sent. */
    private boolean send(AuthenticationFlowContext context, EmailOtpSettings settings) {
        AuthenticationSessionModel session = context.getAuthenticationSession();
        UserModel user = context.getUser();
        String code = EmailOtp.generate(RANDOM, settings.length());
        Properties messages = messages(context, user);
        String name = user.getFirstName();
        String greeting = name == null || name.isBlank()
                ? text(messages, "emailOtpEmailGreetingAnonymous")
                : text(messages, "emailOtpEmailGreeting", name);
        String intro = text(messages, "emailOtpEmailCode", settings.appName());
        String validity = text(messages, "emailOtpEmailValidity", settings.ttlMinutes());
        String ignore = text(messages, "emailOtpEmailIgnore");
        String plain = greeting + "\n\n" + intro + " " + code + "\n\n" + validity + "\n" + ignore + "\n";
        String html = "<p>" + EmailOtp.escapeHtml(greeting) + "</p><p>" + EmailOtp.escapeHtml(intro) + "</p>"
                + "<p style=\"font-size:28px;font-weight:bold;letter-spacing:6px\">" + code + "</p>"
                + "<p>" + EmailOtp.escapeHtml(validity) + "</p><p>" + EmailOtp.escapeHtml(ignore) + "</p>";
        try {
            context.getSession().getProvider(EmailSenderProvider.class).send(context.getRealm().getSmtpConfig(), user,
                    text(messages, "emailOtpEmailSubject", settings.appName()), plain, html);
        } catch (EmailException e) {
            LOG.warnf("Email OTP: could not send the code to account %s: %s", user.getUsername(), e.getMessage());
            return false;
        }
        session.setAuthNote(NOTE_CODE, code);
        session.setAuthNote(NOTE_EXPIRES, String.valueOf(System.currentTimeMillis() / 1000 + settings.ttlSeconds()));
        session.setAuthNote(NOTE_FAILED, "0");
        session.setAuthNote(NOTE_SENDS, String.valueOf(number(session, NOTE_SENDS) + 1));
        return true;
    }

    private static EmailOtpSettings settings(AuthenticationFlowContext context) {
        RealmModel realm = context.getRealm();
        String realmName = realm.getDisplayName() == null || realm.getDisplayName().isBlank()
                ? realm.getName() : realm.getDisplayName();
        var config = context.getAuthenticatorConfig();
        return EmailOtpSettings.from(config == null ? null : config.getConfig(), realmName);
    }

    private static LoginFormsProvider form(AuthenticationFlowContext context, EmailOtpSettings settings) {
        return context.form().setAttribute("ttlMinutes", settings.ttlMinutes()).setAttribute("codeLength", settings.length());
    }

    private static Response errorPage(AuthenticationFlowContext context, String messageKey) {
        return context.form().setError(messageKey).createErrorPage(Response.Status.UNAUTHORIZED);
    }

    /** Login theme messages in the user's language (this extension's messages included, realm overrides applied). */
    private static Properties messages(AuthenticationFlowContext context, UserModel user) {
        KeycloakSession session = context.getSession();
        Locale locale = session.getContext().resolveLocale(user);
        try {
            Theme theme = session.theme().getTheme(Theme.Type.LOGIN);
            return theme.getEnhancedMessages(context.getRealm(), locale);
        } catch (IOException e) {
            LOG.warnf("Email OTP: could not load the login theme messages: %s", e.getMessage());
            return new Properties();
        }
    }

    static String text(Properties messages, String key, Object... args) {
        String pattern = messages.getProperty(key, key);
        return args.length == 0 ? pattern : new MessageFormat(pattern).format(args);
    }

    private static void clear(AuthenticationSessionModel session) {
        session.removeAuthNote(NOTE_CODE);
        session.removeAuthNote(NOTE_EXPIRES);
        session.removeAuthNote(NOTE_FAILED);
    }

    private static int number(AuthenticationSessionModel session, String note) {
        return Integer.parseInt(note(session, note, "0"));
    }

    private static String note(AuthenticationSessionModel session, String note, String fallback) {
        String value = session.getAuthNote(note);
        return value == null ? fallback : value;
    }

    @Override
    public boolean requiresUser() {
        return true;
    }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) {
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {
        // Nothing for the user to set up: the address comes from the account
    }

    @Override
    public void close() {
    }
}
