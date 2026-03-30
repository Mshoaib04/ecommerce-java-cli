package com.ecommerce.service;

import com.ecommerce.model.*;
import com.ecommerce.event.*;
import com.ecommerce.logging.AuditLogger;

import java.util.*;

public class CartService {
    private final Map<String, Cart> userCarts = new HashMap<>();
    private final ProductService productService;
    private final AuditLogger logger;
    private final EventBus eventBus;

    public CartService(ProductService productService, AuditLogger logger, EventBus eventBus) {
        this.productService = productService;
        this.logger = logger;
        this.eventBus = eventBus;
    }

    private Cart getOrCreateCart(String userId) {
        return userCarts.computeIfAbsent(userId, Cart::new);
    }

    public void addToCart(String userId, String productId, int qty) {
        if (qty <= 0) throw new IllegalArgumentException("Quantity must be positive");
        Product product = productService.getProduct(productId);

        Cart cart = getOrCreateCart(userId);
        int alreadyReserved = cart.hasItem(productId) ? cart.getItem(productId).getQuantity() : 0;
        int additionalNeeded = qty - alreadyReserved;

        if (additionalNeeded > 0) {
            boolean reserved = product.reserve(additionalNeeded);
            if (!reserved)
                throw new IllegalStateException("Insufficient stock for " + product.getName()
                        + ". Available: " + product.getAvailableStock());
        } else if (additionalNeeded < 0) {
            product.releaseReservation(-additionalNeeded);
        }

        if (cart.hasItem(productId)) {
            cart.getItem(productId).setQuantity(qty);
        } else {
            cart.addItem(new CartItem(productId, qty));
        }

        logger.log(userId, "CART_ADD", "product=" + productId + " qty=" + qty);
        eventBus.publish(new AppEvent(AppEvent.Type.STOCK_RESERVED, productId,
                "user=" + userId + " qty=" + qty));
    }

    public void removeFromCart(String userId, String productId) {
        Cart cart = getOrCreateCart(userId);
        CartItem item = cart.getItem(productId);
        if (item == null) throw new NoSuchElementException("Item not in cart: " + productId);

        productService.getProduct(productId).releaseReservation(item.getQuantity());
        cart.removeItem(productId);

        logger.log(userId, "CART_REMOVE", "product=" + productId);
        eventBus.publish(new AppEvent(AppEvent.Type.STOCK_RELEASED, productId,
                "user=" + userId + " qty=" + item.getQuantity()));
    }

    public void updateQuantity(String userId, String productId, int newQty) {
        if (newQty <= 0) { removeFromCart(userId, productId); return; }
        addToCart(userId, productId, newQty);
        logger.log(userId, "CART_UPDATE", "product=" + productId + " newQty=" + newQty);
    }

    public void clearCart(String userId) {
        Cart cart = userCarts.get(userId);
        if (cart == null) return;
        for (CartItem item : cart.getItemList()) {
            productService.getProduct(item.getProductId()).releaseReservation(item.getQuantity());
        }
        cart.clear();
        logger.log(userId, "CART_CLEARED", "all reservations released");
    }

    public void viewCart(String userId) {
        Cart cart = userCarts.get(userId);
        if (cart == null || cart.isEmpty()) {
            System.out.println("  Cart is empty for user: " + userId);
            return;
        }
        System.out.println("  Cart for user: " + userId);
        System.out.println("  " + "-".repeat(55));
        double total = 0;
        for (CartItem item : cart.getItemList()) {
            Product p = productService.getProduct(item.getProductId());
            double lineTotal = p.getPrice() * item.getQuantity();
            total += lineTotal;
            System.out.printf("  %-10s %-20s x%d @ $%.2f = $%.2f%n",
                    item.getProductId(), p.getName(), item.getQuantity(), p.getPrice(), lineTotal);
        }
        System.out.printf("  %s%n  Subtotal: $%.2f%n", "-".repeat(55), total);
    }

    public Cart getCart(String userId) {
        return userCarts.getOrDefault(userId, new Cart(userId));
    }

    public Map<String, Cart> getAllCarts() { return Collections.unmodifiableMap(userCarts); }
}
