package com.ecommerce.model;

import java.time.Instant;

public class CartItem {
    private final String productId;
    private int quantity;
    private final Instant reservedAt;

    public CartItem(String productId, int quantity) {
        this.productId = productId;
        this.quantity = quantity;
        this.reservedAt = Instant.now();
    }

    public String getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public Instant getReservedAt() { return reservedAt; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    @Override
    public String toString() {
        return String.format("Product: %-10s Qty: %d (reserved at %s)", productId, quantity, reservedAt);
    }
}
