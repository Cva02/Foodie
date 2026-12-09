
package com.foodie.admin.rider.security;

public final class RiderPasswordResetRequests {

    private RiderPasswordResetRequests() {
    }

    public record RequestOtp(String email) {
    }

    public record Confirm(
            String requestId,
            String email,
            String otp,
            String newPassword
    ) {
    }
}
