
package com.foodie.admin.seller.security;

import com.foodie.admin.seller.security.SellerPasswordResetRequests.Confirm;
import com.foodie.admin.seller.security.SellerPasswordResetRequests.RequestOtp;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/seller/auth")
public class SellerAuthController {

    private final SellerAuthService authService;
    private final SellerPasswordResetService passwordResetService;

    public SellerAuthController(
            SellerAuthService authService,
            SellerPasswordResetService passwordResetService) {

        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/login")
    public Map<String, Object> login(
            @Valid @RequestBody SellerLoginRequest request) {

        return authService.login(
                request.email(),
                request.password()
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
