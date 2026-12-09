
package com.foodie.admin.service;

import com.foodie.admin.model.Admin;
import com.foodie.admin.repository.AdminRepository;
import com.foodie.admin.security.AuthService;
import com.foodie.common.email.EmailOtpService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AdminPasswordResetService {

    private record ResetChallenge(
            String username,
            String otpHash,
            Instant expiresAt,
            int failedAttempts
    ) {
    }

    private static final String REQUEST_MESSAGE =
            "If the admin account exists, an OTP has been sent or may be resent after a short wait.";

    private static final int MAX_ATTEMPTS = 5;
    private static final long RESEND_COOLDOWN_SECONDS = 60;

    private final AdminRepository admins;
    private final PasswordEncoder passwordEncoder;
    private final EmailOtpService emailOtpService;
    private final AuthService auth;
    private final String recoveryEmail;
    private final int otpExpiryMinutes;

    private final Map<String, ResetChallenge> challenges =
            new ConcurrentHashMap<>();

    private final Map<String, Instant> lastRequests =
            new ConcurrentHashMap<>();

    public AdminPasswordResetService(
            AdminRepository admins,
            PasswordEncoder passwordEncoder,
            EmailOtpService emailOtpService,
            AuthService auth,
            @Value("${foodie.admin.recovery-email:}") String recoveryEmail,
            @Value("${foodie.password-reset.otp-expiry-minutes:5}")
            int otpExpiryMinutes) {

        this.admins = admins;
        this.passwordEncoder = passwordEncoder;
        this.emailOtpService = emailOtpService;
        this.auth = auth;
        this.recoveryEmail = recoveryEmail;
        this.otpExpiryMinutes = Math.max(1, otpExpiryMinutes);
    }

    public synchronized Map<String, String> requestOtp(String username) {

        String normalizedUsername =
                username == null ? "" : username.trim();

        String requestId = UUID.randomUUID().toString();

        Admin admin = admins.findByUsername(normalizedUsername)
                .orElse(null);

        if (admin == null) {
            return Map.of(
                    "message", REQUEST_MESSAGE,
                    "requestId", requestId
            );
        }

        Instant now = Instant.now();

        challenges.entrySet().removeIf(
                entry -> !entry.getValue().expiresAt().isAfter(now)
        );

        String adminUsername = admin.getUsername();

        String existingRequestId = challenges.entrySet().stream()
                .filter(entry -> entry.getValue().username()
                        .equalsIgnoreCase(adminUsername))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);

        Instant lastRequest = lastRequests.get(adminUsername);

        if (lastRequest != null
                && now.isBefore(lastRequest.plusSeconds(
                        RESEND_COOLDOWN_SECONDS))) {

            if (existingRequestId != null) {
                requestId = existingRequestId;
            }

            return Map.of(
                    "message", REQUEST_MESSAGE,
                    "requestId", requestId
            );
        }

        try {
            String otpHash = emailOtpService.generateAndSend(
                    recoveryEmail,
                    "Admin"
            );

            if (existingRequestId != null) {
                requestId = existingRequestId;
            }

            challenges.put(
                    requestId,
                    new ResetChallenge(
                            adminUsername,
                            otpHash,
                            now.plusSeconds(otpExpiryMinutes * 60L),
                            0
                    )
            );

            lastRequests.put(adminUsername, now);

        } catch (ResponseStatusException ex) {
            // Keep the response generic; do not expose account details.
        }

        return Map.of(
                "message", REQUEST_MESSAGE,
                "requestId", requestId
        );
    }

    @Transactional
    public synchronized Map<String, String> resetPassword(
            String requestId,
            String username,
            String code,
            String newPassword) {

        String normalizedUsername =
                username == null ? "" : username.trim();

        ResetChallenge challenge = challenges.get(requestId);

        if (challenge == null
                || !challenge.expiresAt().isAfter(Instant.now())
                || !challenge.username().equalsIgnoreCase(
                        normalizedUsername)
                || challenge.failedAttempts() >= MAX_ATTEMPTS) {

            challenges.remove(requestId);

            throw invalidRequest();
        }

        boolean valid = emailOtpService.verify(
                challenge.otpHash(),
                code
        );

        if (!valid) {

            int attempts = challenge.failedAttempts() + 1;

            if (attempts >= MAX_ATTEMPTS) {
                challenges.remove(requestId);
            } else {
                challenges.put(
                        requestId,
                        new ResetChallenge(
                                challenge.username(),
                                challenge.otpHash(),
                                challenge.expiresAt(),
                                attempts
                        )
                );
            }

            throw invalidRequest();
        }

        Admin admin = admins.findByUsername(
                challenge.username()
        ).orElseThrow(this::invalidRequest);

        admin.setPasswordHash(
                passwordEncoder.encode(newPassword)
        );

        admins.save(admin);

        challenges.remove(requestId);
        lastRequests.remove(admin.getUsername());

        auth.revokeSessionsFor(admin.getUsername());

        return Map.of(
                "message",
                "Password updated. Sign in with your new password."
        );
    }

    private ResponseStatusException invalidRequest() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired OTP. Please request a new password reset."
        );
    }
}
