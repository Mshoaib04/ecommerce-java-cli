package com.ecommerce.model;

import java.time.Instant;

public final class AuditLog {
    private final Instant timestamp;
    private final String userId;
    private final String action;
    private final String details;

    public AuditLog(String userId, String action, String details) {
        this.timestamp = Instant.now();
        this.userId = userId;
        this.action = action;
        this.details = details;
    }

    public Instant getTimestamp() { return timestamp; }
    public String getUserId() { return userId; }
    public String getAction() { return action; }
    public String getDetails() { return details; }

    @Override
    public String toString() {
        return String.format("[%s] %-10s %-25s %s", timestamp, userId, action, details);
    }
}
