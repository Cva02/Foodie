package com.foodie.admin.service;

import com.foodie.common.invoice.InvoicePdfService;
import com.foodie.customer.model.OrderEntity;
import com.foodie.customer.model.Restaurant;
import com.foodie.customer.model.User;
import com.foodie.customer.repo.Repos.OrderRepo;
import com.foodie.customer.repo.Repos.RestaurantRepo;
import com.foodie.customer.repo.Repos.UserRepo;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminInvoiceService {

    private final OrderRepo orders;
    private final UserRepo users;
    private final RestaurantRepo restaurants;
    private final InvoicePdfService invoicePdf;

    public AdminInvoiceService(
            OrderRepo orders,
            UserRepo users,
            RestaurantRepo restaurants,
            InvoicePdfService invoicePdf) {
        this.orders = orders;
        this.users = users;
        this.restaurants = restaurants;
        this.invoicePdf = invoicePdf;
    }

    @Transactional(readOnly = true)
    public byte[] downloadInvoice(Long orderId) {

        OrderEntity order = orders.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        User customer = users.findById(order.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));

        Restaurant restaurant = restaurants.findById(order.getRestaurantId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Restaurant not found"));

        return invoicePdf.generate(order, customer, restaurant);
    }
}
