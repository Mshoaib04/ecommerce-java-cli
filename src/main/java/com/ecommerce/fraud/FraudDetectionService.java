package com.ecommerce.fraud;

import com.ecommerce.event.*;
import com.ecommerce.logging.AuditLogger;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class FraudDetectionService {
    private final Map<String, List<Instant>> orderTimestamps = new HashMap<>();
    private final Set<String> flaggedUsers = new HashSet<>();
    private final AuditLogger logger;
    private final EventBus eventBus;

    private static final int MAX_ORDERS_PER_MINUTE = 3;
    private static final double HIGH_VALUE_THRESHOLD = 5000.0;

    public FraudDetectionService(AuditLogger logger, EventBus eventBus) {
        this.logger = logger;
        this.eventBus = eventBus;
    }

    public boolean checkOrder(String userId, double orderTotal) {
        boolean suspicious = false;

        // Rule 1: Velocity check (3 orders in 1 minute)
        List<Instant> timestamps = orderTimestamps.computeIfAbsent(userId, k -> new ArrayList<>());
        Instant oneMinuteAgo = Instant.now().minus(1, ChronoUnit.MINUTES);
        timestamps.removeIf(t -> t.isBefore(oneMinuteAgo));
        timestamps.add(Instant.now());

        if (timestamps.size() >= MAX_ORDERS_PER_MINUTE) {
            System.out.println("  🚨 FRAUD ALERT: User " + userId + " placed "
                    + timestamps.size() + " orders in 1 minute!");
            flagUser(userId, "VELOCITY_FRAUD");
            suspicious = true;
        }

        // Rule 2: High-value order
        if (orderTotal >= HIGH_VALUE_THRESHOLD) {
            System.out.printf("  🚨 FRAUD ALERT: High-value order $%.2f by user %s%n", orderTotal, userId);
            flagUser(userId, "HIGH_VALUE_ORDER");
            suspicious = true;
        }

        return suspicious;
    }

    private void flagUser(String userId, String reason) {
        flaggedUsers.add(userId);
        logger.log(userId, "FRAUD_FLAGGED", "reason=" + reason);
        eventBus.publish(new AppEvent(AppEvent.Type.FRAUD_DETECTED, userId, "reason=" + reason));
    }

    public boolean isFlagged(String userId) { return flaggedUsers.contains(userId); }

    public void printFlaggedUsers() {
        if (flaggedUsers.isEmpty()) { System.out.println("  No flagged users."); return; }
        System.out.println("  Flagged users: " + flaggedUsers);
    }

    public void clearFlag(String userId) {
        flaggedUsers.remove(userId);
        System.out.println("  ✓ Cleared fraud flag for: " + userId);
    }
}
