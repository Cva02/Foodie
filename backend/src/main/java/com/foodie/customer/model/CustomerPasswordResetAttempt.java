
package com.foodie.customer.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
    name = "customer_password_reset_attempts",
    indexes = {
        @Index(
            name = "idx_customer_reset_attempt_user_time",
            columnList = "user_id, requested_at"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class CustomerPasswordResetAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();
}
