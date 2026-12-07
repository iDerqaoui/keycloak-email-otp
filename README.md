# Keycloak email OTP

A Keycloak authenticator that adds a second sign-in step: after the password, a one-time numeric code is sent to the
email address of the account, and the user types it in.

Keycloak 26 has no built-in way to send a sign-in code by email (only authenticator apps). This extension adds one,
with no dependency other than Keycloak itself.

- Code drawn from a cryptographic random generator, compared in constant time.
- Valid 5 minutes, 5 wrong attempts, 3 codes per sign-in by default (configurable).
- The code stays on the server, in the authentication session. It is never logged. The page shows the address only
  partly (`j•••@example.org`).
- Wrong codes count as failed logins for Keycloak's brute force protection.
- A "Send a new code" button.
- English and French texts, in the email and on the page. The email follows the user's language.
- Accounts without an email address are refused with a clear message: no one gets in without the second step.

Built and tested with **Keycloak 26.0** and **Java 17**.

## Install

1. Download `keycloak-email-otp-<version>.jar` from the [releases](../../releases), or build it (see below).
2. Copy it into `/opt/keycloak/providers/`. In a Docker image:

   ```dockerfile
   FROM quay.io/keycloak/keycloak:26.0
   COPY keycloak-email-otp-1.0.0.jar /opt/keycloak/providers/
   ```

   In production mode (`kc.sh start`), Keycloak rebuilds itself at startup to pick up the provider; with an
   optimized image, run `kc.sh build` after copying the jar.
3. Restart Keycloak. The log shows `KC-SERVICES0047: email-otp ... is implementing the internal SPI authenticator`:
   this warning is normal for any custom authenticator.

## Set up a realm

1. **Realm settings > Email**: fill in the SMTP server and the sender address, then **Test connection**.
2. **Authentication**: duplicate the **browser** flow. In its forms sub-flow, after **Username Password Form**, add
   the step **Email OTP** and set it to **Required**.
3. Optional: click the step's settings icon to change the values below.
4. **Action > Bind flow > Browser flow**.

| Setting | Default | Range |
|---|---|---|
| Application name, in the email subject and body | realm display name | |
| Code length | 6 digits | 4 to 10 |
| Validity | 300 seconds | 30 to 3600 |
| Maximum wrong attempts | 5 | 1 to 10 |
| Maximum codes sent per sign-in | 3 | 1 to 10 |

In a realm import file, the same flow reads:

```json
"browserFlow": "browser-email-otp",
"authenticationFlows": [
  {"alias": "browser-email-otp", "providerId": "basic-flow", "topLevel": true, "builtIn": false,
   "authenticationExecutions": [
     {"authenticator": "auth-cookie", "requirement": "ALTERNATIVE", "priority": 10, "autheticatorFlow": false},
     {"flowAlias": "forms-email-otp", "requirement": "ALTERNATIVE", "priority": 20, "autheticatorFlow": true}]},
  {"alias": "forms-email-otp", "providerId": "basic-flow", "topLevel": false, "builtIn": false,
   "authenticationExecutions": [
     {"authenticator": "auth-username-password-form", "requirement": "REQUIRED", "priority": 10, "autheticatorFlow": false},
     {"authenticator": "email-otp", "requirement": "REQUIRED", "priority": 20, "autheticatorFlow": false}]}
]
```

(`autheticatorFlow` is Keycloak's own spelling.) While a Keycloak session is open (cookie), no new code is asked.

**If the mail server is down, nobody can sign in.** Keep a way back: bind the original **browser** flow again.

## Customise

- **Page**: the extension ships `email-otp-form.ftl`, which works with Keycloak's default themes. A custom login theme
  can provide its own `login/email-otp-form.ftl`. It receives `ttlMinutes` and `codeLength`; it must post `code` to
  `${url.loginAction}`, and `resend` to get a new code.
- **Texts**: override any `emailOtp*` key in your theme's `messages_<language>.properties`, or in
  **Realm settings > Localization**. Keys are in `src/main/resources/theme-resources/messages/`.

## Build

```bash
mvn package    # target/keycloak-email-otp-<version>.jar, tests included
```

Pushing a tag such as `v1.0.0` builds the jar and publishes it as a GitHub release.
To target another Keycloak version, change `keycloak.version` in `pom.xml` and test a sign-in.
