package com.foodie.customer.web;

import com.foodie.customer.dto.Dtos.*;
import com.foodie.customer.service.AccountService;
import com.foodie.customer.service.CustomerPasswordResetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customer/auth")
@RequiredArgsConstructor
public class CustomerAuthController {

    private final AccountService accounts;
    private final CustomerPasswordResetService passwordReset;

    @PostMapping("/signup")
    public AuthRes signup(@Valid @RequestBody SignupReq req) {
        return accounts.signup(req);
    }

    @PostMapping("/login")
    public AuthRes login(@Valid @RequestBody LoginReq req) {
        return accounts.login(req);
    }

    @PostMapping("/password-reset/request")
    public PasswordResetRequestRes requestPasswordReset(
            @Valid @RequestBody PasswordResetRequestReq req) {
        return passwordReset.request(req);
    }

    @PostMapping("/password-reset/confirm")
    public void confirmPasswordReset(
            @Valid @RequestBody PasswordResetConfirmReq req) {
        passwordReset.confirm(req);
    }
}
