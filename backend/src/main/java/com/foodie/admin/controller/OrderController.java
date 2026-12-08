package com.foodie.admin.controller;

import com.foodie.admin.model.Order;
import com.foodie.admin.service.AdminService;
import com.foodie.admin.service.AdminInvoiceService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final AdminService service;
    private final AdminInvoiceService invoiceService;

    public OrderController(
            AdminService service,
            AdminInvoiceService invoiceService) {
        this.service = service;
        this.invoiceService = invoiceService;
    }

    @GetMapping
    public List<Order> all() {
        return service.orders();
    }

    @GetMapping("/{orderId}/invoice")
    public ResponseEntity<byte[]> downloadInvoice(
            @PathVariable Long orderId) {

        byte[] pdf = invoiceService.downloadInvoice(orderId);
        String orderNumber = "FD" + (10000 + orderId);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"Foodie-Invoice-" + orderNumber + ".pdf\""
                )
                .body(pdf);
    }
}
