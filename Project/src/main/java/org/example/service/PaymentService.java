package org.example.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.example.model.Payment;
import org.example.repository.PaymentRepository;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

@Service
public class PaymentService {

    @Value("${razorpay.key.id}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;

    @Autowired
    private PaymentRepository paymentRepository;

    private RazorpayClient getRazorpayClient() throws RazorpayException {
        return new RazorpayClient(razorpayKeyId, razorpayKeySecret);
    }


    public PaymentResponse createPaymentOrder(org.example.model.Order order) throws RazorpayException {
        RazorpayClient razorpay = getRazorpayClient();
        
        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", order.getTotalAmount() * 100); // Amount in paise (multiply by 100)
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", order.getId());
        orderRequest.put("notes", new JSONObject().put("orderId", order.getId()).put("userId", order.getUserId()));

        Order razorpayOrder = razorpay.orders.create(orderRequest);
        
        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setAmount(order.getTotalAmount());
        payment.setStatus("PENDING");
        payment.setPaymentId(razorpayOrder.get("id").toString());
        payment.setCreatedAt(Instant.now());
        paymentRepository.save(payment);

        PaymentResponse response = new PaymentResponse();
        response.setPaymentId(razorpayOrder.get("id").toString());
        response.setAmount(order.getTotalAmount());
        response.setCurrency("INR");
        response.setKeyId(razorpayKeyId);
        response.setOrderId(order.getId());
        
        return response;
    }


    public boolean verifyPaymentSignature(String orderId, String paymentId, String signature) {
        try {
            String payload = orderId + "|" + paymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(razorpayKeySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String calculatedSignature = Base64.getEncoder().encodeToString(hash);
            
            return calculatedSignature.equals(signature);
        } catch (Exception e) {
            return false;
        }
    }


    public void handlePaymentSuccess(String orderId, String paymentId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));
        
        payment.setStatus("SUCCESS");
        payment.setPaymentId(paymentId);
        paymentRepository.save(payment);
    }


    public void handlePaymentFailure(String orderId, String paymentId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));
        
        payment.setStatus("FAILED");
        payment.setPaymentId(paymentId);
        paymentRepository.save(payment);
    }

    public static class PaymentResponse {
        private String paymentId;
        private Double amount;
        private String currency;
        private String keyId;
        private String orderId;

        public String getPaymentId() { return paymentId; }
        public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
        public Double getAmount() { return amount; }
        public void setAmount(Double amount) { this.amount = amount; }
        public String getCurrency() { return currency; }
        public void setCurrency(String currency) { this.currency = currency; }
        public String getKeyId() { return keyId; }
        public void setKeyId(String keyId) { this.keyId = keyId; }
        public String getOrderId() { return orderId; }
        public void setOrderId(String orderId) { this.orderId = orderId; }
    }
}
