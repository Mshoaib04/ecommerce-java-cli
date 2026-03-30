package com.ecommerce.model;

import java.time.Instant;
import java.util.List;
import java.util.ArrayList;

public class Order {
    private final String orderId;
    private final String userId;
    private final List<OrderItem> items;
    private double subtotal;
    private double discount;
    private double total;
    private OrderState state;
    private final Instant createdAt;
    private String idempotencyKey;

    public Order(String orderId, String userId, List<OrderItem> items,
                 double subtotal, double discount, String idempotencyKey) {
        this.orderId = orderId;
        this.userId = userId;
        this.items = new ArrayList<>(items);
        this.subtotal = subtotal;
        this.discount = discount;
        this.total = subtotal - discount;
        this.state = OrderState.CREATED;
        this.createdAt = Instant.now();
        this.idempotencyKey = idempotencyKey;
    }

    public String getOrderId() { return orderId; }
    public String getUserId() { return userId; }
    public List<OrderItem> getItems() { return items; }
    public double getSubtotal() { return subtotal; }
    public double getDiscount() { return discount; }
    public double getTotal() { return total; }
    public OrderState getState() { return state; }
    public Instant getCreatedAt() { return createdAt; }
    public String getIdempotencyKey() { return idempotencyKey; }

    public void setState(OrderState newState) {
        this.state = state.transitionTo(newState);
    }

    public void applyRefund(double amount) {
        this.total = Math.max(0, this.total - amount);
    }

    @Override
    public String toString() {
        return String.format("Order[%s] User:%-8s State:%-15s Total:$%.2f Items:%d Created:%s",
                orderId, userId, state, total, items.size(), createdAt);
    }
}
