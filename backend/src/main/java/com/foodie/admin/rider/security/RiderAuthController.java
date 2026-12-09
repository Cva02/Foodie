
package com.foodie.admin.rider.security;

import com.foodie.admin.rider.security.RiderPasswordResetRequests.Confirm;
import com.foodie.admin.rider.security.RiderPasswordResetRequests.RequestOtp;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/rider/auth")
public class RiderAuthController {

    private final RiderAuthService authService;
    private final RiderPasswordResetService passwordResetService;

    public RiderAuthController(
            RiderAuthService authService,
            RiderPasswordResetService passwordResetService) {

        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody RiderLoginRequest request) {

        return ResponseEntity.ok(
                authService.login(request.email(), request.password())
        );
    }

    @PostMapping("/password-reset/request")
    public ResponseEntity<Map<String, String>> requestPasswordReset(
            @RequestBody RequestOtp request) {

        return ResponseEntity.ok(
                passwordResetService.requestOtp(request.email())
        );
    }

    @PostMapping("/password-reset/confirm")
    public ResponseEntity<Map<String, String>> confirmPasswordReset(
            @RequestBody Confirm request) {

        return ResponseEntity.ok(
                passwordResetService.resetPassword(
                        request.requestId(),
                        request.email(),
                        request.otp(),
                        request.newPassword()
                )
        );
    }
}
