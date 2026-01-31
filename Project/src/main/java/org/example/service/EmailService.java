package org.example.service;

import org.example.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    @Autowired
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Value("${app.mail.notification-to:}")
    private String notificationTo;

    @Value("${app.mail.enabled:true}")
    private boolean emailEnabled;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOrderConfirmation(Order order, String recipientEmail) {
        if (!emailEnabled) return;
        String to = (recipientEmail != null && !recipientEmail.isBlank()) ? recipientEmail : notificationTo;
        if (to == null || to.isBlank()) return;
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject("Order Confirmation - #" + order.getId());
            message.setText(
                    "Hi,\n\nYour order has been placed successfully.\n\n" +
                    "Order ID: " + order.getId() + "\n" +
                    "Total Amount: ₹" + order.getTotalAmount() + "\n" +
                    "Status: " + order.getStatus() + "\n\n" +
                    "Thank you for shopping with us!"
            );
            mailSender.send(message);
            log.info("Order confirmation email sent for order {}", order.getId());
        } catch (Exception e) {
            log.warn("Failed to send order confirmation email: {}", e.getMessage());
        }
    }


    public void sendPaymentSuccess(String orderId, String paymentId, double amount, String recipientEmail) {
        if (!emailEnabled) return;
        String to = (recipientEmail != null && !recipientEmail.isBlank()) ? recipientEmail : notificationTo;
        if (to == null || to.isBlank()) return;
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject("Payment Successful - Order #" + orderId);
            message.setText(
                    "Hi,\n\nYour payment was successful.\n\n" +
                    "Order ID: " + orderId + "\n" +
                    "Payment ID: " + paymentId + "\n" +
                    "Amount: ₹" + amount + "\n\n" +
                    "Thank you!"
            );
            mailSender.send(message);
            log.info("Payment success email sent for order {}", orderId);
        } catch (Exception e) {
            log.warn("Failed to send payment success email: {}", e.getMessage());
        }
    }


    public void sendPaymentFailed(String orderId, String paymentId, String recipientEmail) {
        if (!emailEnabled) return;
        String to = (recipientEmail != null && !recipientEmail.isBlank()) ? recipientEmail : notificationTo;
        if (to == null || to.isBlank()) return;
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject("Payment Failed - Order #" + orderId);
            message.setText(
                    "Hi,\n\nYour payment could not be processed.\n\n" +
                    "Order ID: " + orderId + "\n" +
                    "Payment ID: " + (paymentId != null ? paymentId : "N/A") + "\n\n" +
                    "Please try again or contact support."
            );
            mailSender.send(message);
            log.info("Payment failed email sent for order {}", orderId);
        } catch (Exception e) {
            log.warn("Failed to send payment failed email: {}", e.getMessage());
        }
    }
}
