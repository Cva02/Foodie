
package com.foodie.customer.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "customer_password_resets")
@Getter
@Setter
@NoArgsConstructor
public class CustomerPasswordReset {

    @Id
    @Column(length = 36)
    private String requestId;

    @Column(nullable = false)
    private Long userId;

    // Retained for historical records; new email challenges need not use it.
    @Column(nullable = true, length = 15)
    private String mobile;

    // Nullable so existing database records can be preserved.
    @Column(nullable = true, length = 254)
    private String email;

    // Store a password-encoded OTP, never the plain OTP.
    @Column(nullable = true, length = 100)
    private String otpHash;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int failedAttempts = 0;

    @Column(nullable = false)
    private boolean used = false;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
