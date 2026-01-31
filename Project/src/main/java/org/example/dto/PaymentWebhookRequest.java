package org.example.dto;

import lombok.Data;

@Data
public class PaymentWebhookRequest {
    private String orderId;
    private String status;
    private String paymentId;
    private String signature;
}