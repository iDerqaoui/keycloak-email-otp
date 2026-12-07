package io.github.iderqaoui.keycloak.emailotp;

import java.util.List;
import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel.Requirement;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.provider.ProviderConfigurationBuilder;

/** Registers the "Email OTP" step in Keycloak authentication flows. */
public class EmailOtpAuthenticatorFactory implements AuthenticatorFactory {

    public static final String ID = "email-otp";
    private static final EmailOtpAuthenticator INSTANCE = new EmailOtpAuthenticator();

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayType() {
        return "Email OTP";
    }

    @Override
    public String getHelpText() {
        return "Sends a one-time numeric code to the email address of the account and asks the user to type it.";
    }

    @Override
    public String getReferenceCategory() {
        return "otp";
    }

    @Override
    public boolean isConfigurable() {
        return true;
    }

    @Override
    public Requirement[] getRequirementChoices() {
        return new Requirement[] {Requirement.REQUIRED, Requirement.ALTERNATIVE, Requirement.DISABLED};
    }

    @Override
    public boolean isUserSetupAllowed() {
        return false;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return ProviderConfigurationBuilder.create()
                .property().name(EmailOtpSettings.APP_NAME).label("Application name")
                .helpText("Name shown in the email subject and body. Defaults to the realm display name.")
                .type(ProviderConfigProperty.STRING_TYPE).add()
                .property().name(EmailOtpSettings.LENGTH).label("Code length")
                .helpText("Number of digits, 4 to 10.").type(ProviderConfigProperty.STRING_TYPE)
                .defaultValue(String.valueOf(EmailOtpSettings.DEFAULT_LENGTH)).add()
                .property().name(EmailOtpSettings.TTL).label("Validity (seconds)")
                .helpText("How long a code stays valid, 30 to 3600 seconds.").type(ProviderConfigProperty.STRING_TYPE)
                .defaultValue(String.valueOf(EmailOtpSettings.DEFAULT_TTL)).add()
                .property().name(EmailOtpSettings.MAX_ATTEMPTS).label("Maximum wrong attempts")
                .helpText("After this many wrong codes, the user must sign in again.").type(ProviderConfigProperty.STRING_TYPE)
                .defaultValue(String.valueOf(EmailOtpSettings.DEFAULT_MAX_ATTEMPTS)).add()
                .property().name(EmailOtpSettings.MAX_SENDS).label("Maximum codes sent")
                .helpText("Codes sent per sign-in, the first one included.").type(ProviderConfigProperty.STRING_TYPE)
                .defaultValue(String.valueOf(EmailOtpSettings.DEFAULT_MAX_SENDS)).add()
                .build();
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return INSTANCE;
    }

    @Override
    public void init(Config.Scope config) {
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }
}
