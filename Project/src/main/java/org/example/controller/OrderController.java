package org.example.controller;

import org.example.model.Order;
import org.example.model.OrderItem;
import org.example.service.OrderService;
import org.example.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    @Autowired
    private OrderService orderService;
    
    @Autowired
    private PaymentService paymentService;

    private String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (String) auth.getPrincipal();
    }

    private boolean isAdmin() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> a.equals("ROLE_ADMIN"));
    }

    private void ensureCanAccessOrder(Order order) {
        String currentUserId = getCurrentUserId();
        if (!order.getUserId().equals(currentUserId) && !isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only access your own orders");
        }
    }

    @PostMapping
    public Order createOrder() {
        return orderService.createOrder(getCurrentUserId());
    }
    
    @GetMapping("/{orderId}")
    public Order getOrder(@PathVariable String orderId) {
        Order order = orderService.getOrderById(orderId);
        ensureCanAccessOrder(order);
        return order;
    }
    
    @GetMapping("/{orderId}/items")
    public List<OrderItem> getOrderItems(@PathVariable String orderId) {
        Order order = orderService.getOrderById(orderId);
        ensureCanAccessOrder(order);
        return orderService.getOrderItems(orderId);
    }
    
    @PostMapping("/{orderId}/payment")
    public PaymentService.PaymentResponse initiatePayment(@PathVariable String orderId) {
        Order order = orderService.getOrderById(orderId);
        ensureCanAccessOrder(order);
        try {
            return paymentService.createPaymentOrder(order);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create payment order: " + e.getMessage());
        }
    }
}
