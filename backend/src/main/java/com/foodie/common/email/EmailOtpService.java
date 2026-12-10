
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

    private final RestClient restClient;
    private final PasswordEncoder passwordEncoder;
    private final String apiKey;
    private final String fromEmail;
    private final int expiryMinutes;

    public EmailOtpService(
            RestClient.Builder restClientBuilder,
            PasswordEncoder passwordEncoder,
            @Value("${foodie.mail.api-key:}") String apiKey,
            @Value("${foodie.mail.from:Foodie <onboarding@resend.dev>}")
            String fromEmail,
            @Value("${foodie.password-reset.otp-expiry-minutes:5}")
            int expiryMinutes) {

        this.restClient = restClientBuilder
                .baseUrl("https://api.resend.com")
                .build();

        this.passwordEncoder = passwordEncoder;
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
        this.expiryMinutes = Math.max(1, expiryMinutes);
    }

    public String generateAndSend(String recipient, String portal) {

        if (recipient == null || recipient.isBlank()
                || apiKey == null || apiKey.isBlank()
                || fromEmail == null || fromEmail.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email service is not configured."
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

        try {
            restClient.post()
                    .uri("/emails")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + apiKey
                    )
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "from", fromEmail,
                            "to", List.of(recipient.trim()),
                            "subject", "Foodie - Password Reset OTP",
                            "text", emailText
                    ))
                    .retrieve()
                    .toBodilessEntity();

        } catch (RestClientException ex) {

            log.error(
                    "Foodie OTP email delivery failed: {}",
                    ex.getMessage()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to send the password reset email. Please try again later."
            );
        }

        return passwordEncoder.encode(otp);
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
