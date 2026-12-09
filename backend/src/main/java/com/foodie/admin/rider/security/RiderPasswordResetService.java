
package com.foodie.admin.rider.security;

import com.foodie.admin.model.PortalAccount;
import com.foodie.admin.model.Rider;
import com.foodie.admin.repository.PortalAccountRepository;
import com.foodie.admin.repository.RiderRepository;
import com.foodie.common.email.EmailOtpService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RiderPasswordResetService {

    private record ResetChallenge(
            Long accountId,
            String otpHash,
            Instant expiresAt,
            int failedAttempts
    ) {
    }

    private static final String REQUEST_MESSAGE =
            "If the Rider account exists, an OTP has been sent or may be resent after a short wait.";

    private static final int MAX_ATTEMPTS = 5;
    private static final long RESEND_COOLDOWN_SECONDS = 60;

    private final PortalAccountRepository accounts;
    private final RiderRepository riders;
    private final EmailOtpService emailOtpService;
    private final PasswordEncoder passwordEncoder;
    private final int otpExpiryMinutes;

    private final Map<String, ResetChallenge> challenges =
            new ConcurrentHashMap<>();

    private final Map<Long, Instant> lastRequests =
            new ConcurrentHashMap<>();

    public RiderPasswordResetService(
            PortalAccountRepository accounts,
            RiderRepository riders,
            EmailOtpService emailOtpService,
            PasswordEncoder passwordEncoder,
            @Value("${foodie.password-reset.otp-expiry-minutes:5}")
            int otpExpiryMinutes) {

        this.accounts = accounts;
        this.riders = riders;
        this.emailOtpService = emailOtpService;
        this.passwordEncoder = passwordEncoder;
        this.otpExpiryMinutes = Math.max(1, otpExpiryMinutes);
    }

    public synchronized Map<String, String> requestOtp(String email) {

        String normalizedEmail =
                email == null ? "" : email.trim();

        String requestId = UUID.randomUUID().toString();

        PortalAccount account = accounts
                .findByEmailIgnoreCaseAndRole(
                        normalizedEmail,
                        "RIDER"
                )
                .orElse(null);

        if (account == null
                || !"ACTIVE".equalsIgnoreCase(account.getStatus())
                || account.getProfileId() == null
                || account.getProfileId().isBlank()) {
            return genericResponse(requestId);
        }

        Rider rider = riders.findById(account.getProfileId())
                .orElse(null);

        if (rider == null
                || "SUSPENDED".equalsIgnoreCase(rider.getStatus())
                || (!"OFFLINE".equalsIgnoreCase(rider.getStatus())
                && !"ONLINE".equalsIgnoreCase(rider.getStatus())
                && !"ON_DELIVERY".equalsIgnoreCase(rider.getStatus()))) {
            return genericResponse(requestId);
        }

        Instant now = Instant.now();

        challenges.entrySet().removeIf(
                entry -> !entry.getValue().expiresAt().isAfter(now)
        );

        Long accountId = account.getId();

        Instant lastRequest = lastRequests.get(accountId);

        if (lastRequest != null
                && now.isBefore(lastRequest.plusSeconds(
                        RESEND_COOLDOWN_SECONDS))) {

            String existingRequestId = challenges.entrySet().stream()
                    .filter(entry -> entry.getValue().accountId()
                            .equals(accountId))
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse(requestId);

            return genericResponse(existingRequestId);
        }

        try {
            String otpHash = emailOtpService.generateAndSend(
                    account.getEmail(),
                    "Rider"
            );

            String existingRequestId = challenges.entrySet().stream()
                    .filter(entry -> entry.getValue().accountId()
                            .equals(accountId))
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse(requestId);

            challenges.put(
                    existingRequestId,
                    new ResetChallenge(
                            accountId,
                            otpHash,
                            now.plusSeconds(otpExpiryMinutes * 60L),
                            0
                    )
            );

            lastRequests.put(accountId, now);

            return genericResponse(existingRequestId);

        } catch (ResponseStatusException ex) {
            return genericResponse(requestId);
        }
    }

    public synchronized Map<String, String> resetPassword(
            String requestId,
            String email,
            String otp,
            String newPassword) {

        ResetChallenge challenge = challenges.get(requestId);

        String normalizedEmail =
                email == null ? "" : email.trim();

        if (challenge == null
                || !challenge.expiresAt().isAfter(Instant.now())
                || challenge.failedAttempts() >= MAX_ATTEMPTS) {

            challenges.remove(requestId);
            throw invalidRequest();
        }

        PortalAccount account = accounts.findById(
                challenge.accountId()
        ).orElseThrow(this::invalidRequest);

        if (!normalizedEmail.equalsIgnoreCase(account.getEmail())
                || !"RIDER".equalsIgnoreCase(account.getRole())
                || !"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw invalidRequest();
        }

        Rider rider = riders.findById(account.getProfileId())
                .orElseThrow(this::invalidRequest);

        if ("SUSPENDED".equalsIgnoreCase(rider.getStatus())
                || (!"OFFLINE".equalsIgnoreCase(rider.getStatus())
                && !"ONLINE".equalsIgnoreCase(rider.getStatus())
                && !"ON_DELIVERY".equalsIgnoreCase(rider.getStatus()))) {
            throw invalidRequest();
        }

        boolean valid = emailOtpService.verify(
                challenge.otpHash(),
                otp
        );

        if (!valid) {

            int attempts = challenge.failedAttempts() + 1;

            if (attempts >= MAX_ATTEMPTS) {
                challenges.remove(requestId);
                lastRequests.remove(challenge.accountId());
            } else {
                challenges.put(
                        requestId,
                        new ResetChallenge(
                                challenge.accountId(),
                                challenge.otpHash(),
                                challenge.expiresAt(),
                                attempts
                        )
                );
            }

            throw invalidRequest();
        }

        account.setPasswordHash(
                passwordEncoder.encode(newPassword)
        );

        accounts.save(account);

        challenges.entrySet().removeIf(
                entry -> entry.getValue().accountId()
                        .equals(challenge.accountId())
        );

        lastRequests.remove(challenge.accountId());

        return Map.of(
                "message",
                "Password updated. Sign in with your new password."
        );
    }

    private Map<String, String> genericResponse(String requestId) {
        return Map.of(
                "message", REQUEST_MESSAGE,
                "requestId", requestId
        );
    }

    private ResponseStatusException invalidRequest() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired OTP. Please request a new password reset."
        );
    }
}
