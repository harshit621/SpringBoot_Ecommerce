package org.example.controller;

import org.example.dto.PaymentWebhookRequest;
import org.example.model.Order;
import org.example.repository.OrderRepository;
import org.example.service.EmailService;
import org.example.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {

    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private PaymentService paymentService;

    @Autowired
    private EmailService emailService;

    // This is the endpoint Razorpay calls after payment
    @PostMapping("/payment")
    public String handlePaymentWebhook(@RequestBody PaymentWebhookRequest request) {
        String orderId = request.getOrderId();
        String paymentId = request.getPaymentId();
        String status = request.getStatus();
        String signature = request.getSignature(); // Razorpay signature for verification

        // Find the order
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        // Verify Razorpay signature (if provided)
        if (signature != null && !signature.isEmpty()) {
            boolean isValid = paymentService.verifyPaymentSignature(orderId, paymentId, signature);
            if (!isValid) {
                order.setStatus("FAILED");
                orderRepository.save(order);
                return "Invalid signature - Payment rejected";
            }
        }

        // Update payment and order status based on payment result
        if ("SUCCESS".equals(status) || "paid".equalsIgnoreCase(status)) {
            paymentService.handlePaymentSuccess(orderId, paymentId);
            order.setStatus("PAID");
            orderRepository.save(order);
            emailService.sendPaymentSuccess(orderId, paymentId, order.getTotalAmount(), null);
        } else {
            paymentService.handlePaymentFailure(orderId, paymentId);
            order.setStatus("FAILED");
            orderRepository.save(order);
            emailService.sendPaymentFailed(orderId, paymentId, null);
        }

        return "Webhook Processed: Order " + orderId + " is now " + order.getStatus();
    }
}