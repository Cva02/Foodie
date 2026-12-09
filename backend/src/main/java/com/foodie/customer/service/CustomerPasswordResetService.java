
package com.foodie.customer.service;

import com.foodie.common.email.EmailOtpService;
import com.foodie.customer.dto.Dtos.PasswordResetConfirmReq;
import com.foodie.customer.dto.Dtos.PasswordResetRequestReq;
import com.foodie.customer.dto.Dtos.PasswordResetRequestRes;
import com.foodie.customer.model.CustomerPasswordReset;
import com.foodie.customer.model.CustomerPasswordResetAttempt;
import com.foodie.customer.model.User;
import com.foodie.customer.repo.Repos.CustomerPasswordResetAttemptRepo;
import com.foodie.customer.repo.Repos.CustomerPasswordResetRepo;
import com.foodie.customer.repo.Repos.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerPasswordResetService {

    private static final String REQUEST_MESSAGE =
            "If the account exists, an OTP has been sent or may be resent after a short wait.";

    private static final int MAX_REQUESTS = 5;
    private static final int MAX_ATTEMPTS = 5;
    private static final long REQUEST_WINDOW_MINUTES = 15;

    @Value("${foodie.password-reset.otp-expiry-minutes:5}")
    private long otpExpiryMinutes;

    private final UserRepo users;
    private final CustomerPasswordResetRepo resets;
    private final CustomerPasswordResetAttemptRepo resetAttempts;
    private final PasswordEncoder passwordEncoder;
    private final EmailOtpService emailOtpService;

    @Transactional
    public PasswordResetRequestRes request(PasswordResetRequestReq request) {

        String email = request.email().trim().toLowerCase();
        User user = users.findByEmailForUpdate(email).orElse(null);

        if (user == null || user.getEmail() == null
                || user.getEmail().isBlank()) {
            return genericResponse();
        }

        Instant now = Instant.now();
        Instant windowStart = now.minusSeconds(REQUEST_WINDOW_MINUTES * 60);

        long recentRequests =
                resetAttempts.countByUserIdAndRequestedAtAfter(
                        user.getId(),
                        windowStart
                );

        if (recentRequests >= MAX_REQUESTS) {
            return genericResponse();
        }

        CustomerPasswordResetAttempt attempt =
                new CustomerPasswordResetAttempt();
        attempt.setUserId(user.getId());
        attempt.setRequestedAt(now);
        resetAttempts.saveAndFlush(attempt);

        String registeredEmail = user.getEmail().trim();

        CustomerPasswordReset previous =
                resets.findTopByUserIdOrderByCreatedAtDesc(user.getId())
                        .orElse(null);

        boolean canReuse = previous != null
                && !previous.isUsed()
                && previous.getExpiresAt().isAfter(now)
                && previous.getEmail() != null
                && previous.getEmail().equalsIgnoreCase(registeredEmail);

        try {
            String otpHash = emailOtpService.generateAndSend(
                    registeredEmail,
                    "Customer"
            );

            if (canReuse) {
                previous.setEmail(registeredEmail);
                previous.setMobile(null);
                previous.setOtpHash(otpHash);
                previous.setCreatedAt(now);
                previous.setExpiresAt(
                        now.plusSeconds(Math.max(1, otpExpiryMinutes) * 60)
                );
                previous.setFailedAttempts(0);
                resets.save(previous);

                return new PasswordResetRequestRes(
                        previous.getRequestId(),
                        REQUEST_MESSAGE
                );
            }

            CustomerPasswordReset reset = new CustomerPasswordReset();
            reset.setRequestId(UUID.randomUUID().toString());
            reset.setUserId(user.getId());
            reset.setEmail(registeredEmail);
            reset.setMobile(null);
            reset.setOtpHash(otpHash);
            reset.setCreatedAt(now);
            reset.setExpiresAt(
                    now.plusSeconds(Math.max(1, otpExpiryMinutes) * 60)
            );
            reset.setFailedAttempts(0);
            reset.setUsed(false);

            resets.saveAndFlush(reset);

            return new PasswordResetRequestRes(
                    reset.getRequestId(),
                    REQUEST_MESSAGE
            );

        } catch (ResponseStatusException ex) {
            return genericResponse();
        }
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void confirm(PasswordResetConfirmReq request) {

        CustomerPasswordReset initialReset = resets
                .findById(request.requestId())
                .orElseThrow(() -> invalidRequest());

        // Always lock the user before locking the reset challenge.
        User user = users.findByIdForUpdate(initialReset.getUserId())
                .orElseThrow(() -> invalidRequest());

        CustomerPasswordReset reset = resets
                .findByIdForUpdate(request.requestId())
                .orElseThrow(() -> invalidRequest());

        if (!reset.getUserId().equals(user.getId())) {
            throw invalidRequest();
        }

        Instant now = Instant.now();

        if (reset.isUsed()
                || !reset.getExpiresAt().isAfter(now)
                || reset.getFailedAttempts() >= MAX_ATTEMPTS) {
            throw invalidRequest();
        }

        boolean valid = emailOtpService.verify(
                reset.getOtpHash(),
                request.otp()
        );

        if (!valid) {
            reset.setFailedAttempts(reset.getFailedAttempts() + 1);

            if (reset.getFailedAttempts() >= MAX_ATTEMPTS) {
                reset.setUsed(true);
            }

            resets.save(reset);
            throw invalidRequest();
        }

        user.setPasswordHash(
                passwordEncoder.encode(request.newPassword())
        );
        user.setPasswordChangedAt(Instant.now());

        List<CustomerPasswordReset> previousRequests =
                resets.findByUserIdAndUsedFalse(user.getId());

        for (CustomerPasswordReset previous : previousRequests) {
            previous.setUsed(true);
        }

        resets.saveAll(previousRequests);
    }

    private PasswordResetRequestRes genericResponse() {
        return new PasswordResetRequestRes(
                UUID.randomUUID().toString(),
                REQUEST_MESSAGE
        );
    }

    private ResponseStatusException invalidRequest() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired OTP. Please request a new password reset."
        );
    }
}
