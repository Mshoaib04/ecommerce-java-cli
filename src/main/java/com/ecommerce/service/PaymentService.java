package com.ecommerce.service;

import com.ecommerce.logging.AuditLogger;

import java.util.Random;

public class PaymentService {
    private final Random random = new Random();
    private double failureRate = 0.3; // 30% default failure
    private boolean forceFailMode = false;
    private final AuditLogger logger;

    public PaymentService(AuditLogger logger) { this.logger = logger; }

    public boolean processPayment(String orderId, String userId, double amount) {
        System.out.printf("  Processing payment of $%.2f for order %s...%n", amount, orderId);
        simulateDelay(500);

        boolean shouldFail = forceFailMode || random.nextDouble() < failureRate;

        if (shouldFail) {
            logger.log(userId, "PAYMENT_FAILED", "orderId=" + orderId + " amount=" + amount);
            System.out.println("  ✗ Payment FAILED!");
            return false;
        }

        logger.log(userId, "PAYMENT_SUCCESS", "orderId=" + orderId + " amount=" + amount);
        System.out.println("  ✓ Payment SUCCESSFUL!");
        return true;
    }

    private void simulateDelay(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    public void setFailureRate(double rate) {
        this.failureRate = Math.max(0, Math.min(1, rate));
        System.out.println("  Payment failure rate set to " + (int)(rate * 100) + "%");
    }

    public void setForceFailMode(boolean fail) {
        this.forceFailMode = fail;
        System.out.println("  Force-fail mode: " + (fail ? "ON" : "OFF"));
    }

    public double getFailureRate() { return failureRate; }
}
