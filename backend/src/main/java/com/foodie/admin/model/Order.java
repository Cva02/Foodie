package com.foodie.admin.model;

public record Order(
        String id,
        String customerId,
        String customerName,
        String sellerId,
        String sellerName,
        String riderId,
        String riderName,
        String items,
        double amount,
        String status,
        String payment,
        String address,
        String placedAt,
        String orderNumber,
        Long invoiceOrderId) {
}