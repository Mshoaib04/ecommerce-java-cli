package com.ecommerce.util;

import com.ecommerce.model.Product;
import com.ecommerce.service.CartService;
import com.ecommerce.logging.AuditLogger;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ConcurrencySimulator {

    private final CartService cartService;
    private final AuditLogger logger;

    public ConcurrencySimulator(CartService cartService, AuditLogger logger) {
        this.cartService = cartService;
        this.logger = logger;
    }

    /**
     * Simulates N users all trying to grab qty units of the same product concurrently.
     * Only those who find sufficient available stock will succeed.
     */
    public void simulate(String productId, int qtyPerUser, String... userIds) {
        System.out.println("\n  ══════════════════════════════════════════");
        System.out.println("  CONCURRENCY SIMULATION");
        System.out.printf("  Product: %-10s  Qty/user: %d  Users: %d%n",
                productId, qtyPerUser, userIds.length);
        System.out.println("  ══════════════════════════════════════════");

        ExecutorService pool = Executors.newFixedThreadPool(userIds.length);
        CountDownLatch ready = new CountDownLatch(userIds.length);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        for (String userId : userIds) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await(); // all threads start simultaneously
                    cartService.addToCart(userId, productId, qtyPerUser);
                    System.out.printf("  ✓ %-10s SUCCEEDED reserving %d units%n", userId, qtyPerUser);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    System.out.printf("  ✗ %-10s FAILED: %s%n", userId, e.getMessage());
                    failCount.incrementAndGet();
                }
            });
        }

        try {
            ready.await(); // wait until all threads are ready
            start.countDown(); // fire!
            pool.shutdown();
            pool.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("  ──────────────────────────────────────────");
        System.out.printf("  Result → SUCCESS: %d  FAILED: %d%n",
                successCount.get(), failCount.get());
        System.out.println("  ══════════════════════════════════════════\n");
    }
}
