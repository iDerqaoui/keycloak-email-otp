<#-- Email OTP form. A theme can override it by providing its own login/email-otp-form.ftl. -->
<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=true displayInfo=false; section>
  <#if section = "header">
    ${msg("emailOtpTitle")}
  <#elseif section = "form">
    <p>${msg("emailOtpInstruction", ttlMinutes!5)}</p>
    <form id="kc-email-otp-form" class="${properties.kcFormClass!}" action="${url.loginAction}" method="post">
      <div class="${properties.kcFormGroupClass!}">
        <label for="code" class="${properties.kcLabelClass!}">${msg("emailOtpLabel")}</label>
        <input id="code" name="code" type="text" inputmode="numeric" autocomplete="one-time-code"
               maxlength="${(codeLength!6) + 4}" class="${properties.kcInputClass!}" autofocus required>
      </div>
      <div class="${properties.kcFormGroupClass!}">
        <input id="kc-email-otp-submit" type="submit" value="${msg("doSubmit")}"
               class="${properties.kcButtonClass!} ${properties.kcButtonPrimaryClass!} ${properties.kcButtonBlockClass!} ${properties.kcButtonLargeClass!}">
      </div>
    </form>
    <form id="kc-email-otp-resend" action="${url.loginAction}" method="post">
      <input type="hidden" name="resend" value="true">
      <input type="submit" value="${msg("emailOtpResend")}"
             class="${properties.kcButtonClass!} ${properties.kcButtonDefaultClass!} ${properties.kcButtonBlockClass!}">
    </form>
  </#if>
</@layout.registrationLayout>
