package com.ecommerce.event;

import java.time.Instant;

public class AppEvent {
    public enum Type {
        ORDER_CREATED, PAYMENT_SUCCESS, PAYMENT_FAILED,
        INVENTORY_UPDATED, ORDER_CANCELLED, ORDER_SHIPPED,
        ORDER_DELIVERED, STOCK_RESERVED, STOCK_RELEASED,
        FRAUD_DETECTED, RESERVATION_EXPIRED, RETURN_PROCESSED
    }

    private final Type type;
    private final String sourceId;
    private final String payload;
    private final Instant occurredAt;

    public AppEvent(Type type, String sourceId, String payload) {
        this.type = type;
        this.sourceId = sourceId;
        this.payload = payload;
        this.occurredAt = Instant.now();
    }

    public Type getType() { return type; }
    public String getSourceId() { return sourceId; }
    public String getPayload() { return payload; }
    public Instant getOccurredAt() { return occurredAt; }

    @Override
    public String toString() {
        return String.format("[EVENT] %s | %s | %s | %s", occurredAt, type, sourceId, payload);
    }
}
