package org.example.controller;

import org.example.dto.AddToCartRequest;
import org.example.model.CartItem;
import org.example.service.CartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    private String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (String) auth.getPrincipal();
    }

    @PostMapping("/add")
    public CartItem addToCart(@RequestBody AddToCartRequest request) {
        String userId = getCurrentUserId();
        CartItem item = new CartItem();
        item.setUserId(userId);
        item.setProductId(request.getProductId());
        item.setQuantity(request.getQuantity());
        return cartService.addToCart(item);
    }

    @GetMapping
    public List<CartItem> getMyCart() {
        return cartService.getCartByUserId(getCurrentUserId());
    }

    @DeleteMapping("/clear")
    public String clearMyCart() {
        cartService.clearCart(getCurrentUserId());
        return "Cart cleared successfully";
    }
}