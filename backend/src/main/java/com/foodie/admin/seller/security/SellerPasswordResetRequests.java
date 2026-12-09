
package com.foodie.admin.seller.security;

public final class SellerPasswordResetRequests {

    private SellerPasswordResetRequests() {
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
