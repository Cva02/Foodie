
package com.foodie.common.email;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class EmailOtpService {

    private static final Logger log =
        LoggerFactory.getLogger(EmailOtpService.class);

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RestClient brevoClient;
    private final RestClient resendClient;
    private final PasswordEncoder passwordEncoder;

    private final String brevoApiKey;
    private final String brevoFrom;
    private final String resendApiKey;
    private final String resendFrom;
    private final int expiryMinutes;

    public EmailOtpService(
            PasswordEncoder passwordEncoder,
            @Value("${foodie.mail.brevo.api-key:}") String brevoApiKey,
            @Value("${foodie.mail.brevo.from:}") String brevoFrom,
            @Value("${foodie.mail.api-key:}") String resendApiKey,
            @Value("${foodie.mail.from:}") String resendFrom,
            @Value("${foodie.password-reset.otp-expiry-minutes:5}")
            int expiryMinutes) {

        this.brevoClient = RestClient.builder()
                .baseUrl("https://api.brevo.com/v3")
                .build();

        this.resendClient = RestClient.builder()
                .baseUrl("https://api.resend.com")
                .build();

        this.passwordEncoder = passwordEncoder;
        this.brevoApiKey = brevoApiKey;
        this.brevoFrom = brevoFrom;
        this.resendApiKey = resendApiKey;
        this.resendFrom = resendFrom;
        this.expiryMinutes = Math.max(1, expiryMinutes);
    }

    public String generateAndSend(String recipient, String portal) {

        if (recipient == null || recipient.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Recipient email is required."
            );
        }

        String otp = String.format(
                "%06d",
                RANDOM.nextInt(1_000_000)
        );

        String emailText =
                "Hello,\n\n"
                + "Your Foodie " + portal
                + " password reset OTP is: " + otp + "\n\n"
                + "This OTP expires in " + expiryMinutes + " minutes.\n"
                + "Do not share this OTP with anyone.\n\n"
                + "If you did not request this password reset, "
                + "please ignore this email.\n\n"
                + "Regards,\nFoodie Team";

        boolean sent = false;

        // Primary provider: Brevo
        if (isConfigured(brevoApiKey) && isConfigured(brevoFrom)) {
            try {
                brevoClient.post()
                        .uri("/smtp/email")
                        .header("api-key", brevoApiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of(
                                "sender", Map.of(
                                        "name", "Foodie",
                                        "email", brevoFrom.trim()
                                ),
                                "to", List.of(Map.of(
                                        "email", recipient.trim()
                                )),
                                "subject", "Foodie - Password Reset OTP",
                                "textContent", emailText
                        ))
                        .retrieve()
                        .toBodilessEntity();

                sent = true;
                log.info("Foodie OTP email sent through Brevo.");

            } catch (RestClientException ex) {
                log.warn(
                        "Brevo email delivery failed. Trying Resend fallback."
                );
            }
        }

        // Backup provider: Resend
        if (!sent && isConfigured(resendApiKey)
                && isConfigured(resendFrom)) {
            try {
                resendClient.post()
                        .uri("/emails")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + resendApiKey
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of(
                                "from", resendFrom,
                                "to", List.of(recipient.trim()),
                                "subject", "Foodie - Password Reset OTP",
                                "text", emailText
                        ))
                        .retrieve()
                        .toBodilessEntity();

                sent = true;
                log.info("Foodie OTP email sent through Resend fallback.");

            } catch (RestClientException ex) {
                log.error("Resend fallback email delivery failed.");
            }
        }

        if (!sent) {
            log.error("No configured email provider could deliver the OTP.");

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to send the password reset email. Please try again later."
            );
        }

        return passwordEncoder.encode(otp);
    }

    private boolean isConfigured(String value) {
        return value != null && !value.isBlank();
    }

    public boolean verify(String otpHash, String submittedOtp) {

        if (otpHash == null || otpHash.isBlank()
                || submittedOtp == null
                || !submittedOtp.matches("^[0-9]{6}$")) {
            return false;
        }

        return passwordEncoder.matches(submittedOtp, otpHash);
    }
}
