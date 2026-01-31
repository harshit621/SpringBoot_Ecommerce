package org.example.service;
import org.example.model.*;
import org.example.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;

@Service
public class OrderService {
    @Autowired private OrderRepository orderRepository;
    @Autowired private CartService cartService;
    @Autowired private ProductService productService;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderItemRepository orderItemRepository;
    @Autowired private EmailService emailService;
    
    public Order createOrder(String userId){
        List<CartItem> cartItems = cartService.getCartByUserId(userId);
        if(cartItems.isEmpty()) throw new RuntimeException("Cart is Empty");
        List<Product> products = productService.getAllProducts();
        if(products.isEmpty()) throw new RuntimeException("Product is Empty");
        double total = 0;
        for(CartItem item : cartItems){
            Product product = productRepository.findById(item.getProductId()).orElseThrow(()-> new RuntimeException("Product Not Found"));
            if (product.getStock() < item.getQuantity()) {
                throw new RuntimeException("Not enough stock for: " + product.getName());
            }
            total += product.getPrice() * item.getQuantity();
            product.setStock(product.getStock() - item.getQuantity());
            productRepository.save(product);
        }
        Order order = new Order();
        order.setUserId(userId);
        order.setTotalAmount(total);
        order.setStatus("CREATED");
        order.setCreatedAt(Instant.now());
        Order savedOrder = orderRepository.save(order);
        
        for(CartItem cartItem : cartItems){
            Product product = productRepository.findById(cartItem.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product Not Found"));
            
            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(savedOrder.getId());
            orderItem.setProductId(cartItem.getProductId());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setPrice(product.getPrice()); // Capture price at time of purchase
            orderItemRepository.save(orderItem);
        }
        
        cartService.clearCart(userId);

        emailService.sendOrderConfirmation(savedOrder, null);

        return savedOrder;
    }
    public Order getOrderById(String orderId){
        return orderRepository.findById(orderId).orElseThrow(()-> new RuntimeException("Order Not Found"));
    }
    
    public List<OrderItem> getOrderItems(String orderId){
        return orderItemRepository.findByOrderId(orderId);
    }
}
