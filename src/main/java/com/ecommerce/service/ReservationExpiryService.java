package com.ecommerce.service;

import com.ecommerce.model.*;
import com.ecommerce.event.*;
import com.ecommerce.logging.AuditLogger;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.*;

public class ReservationExpiryService {
    private final CartService cartService;
    private final ProductService productService;
    private final AuditLogger logger;
    private final EventBus eventBus;
    private ScheduledExecutorService scheduler;
    private long expirySeconds = 300; // 5 minutes default

    public ReservationExpiryService(CartService cs, ProductService ps,
                                    AuditLogger logger, EventBus eventBus) {
        this.cartService = cs;
        this.productService = ps;
        this.logger = logger;
        this.eventBus = eventBus;
    }

    public void start() {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "reservation-expiry-daemon");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::checkExpirations, 30, 30, TimeUnit.SECONDS);
        System.out.println("  ✓ Reservation expiry service started (TTL=" + expirySeconds + "s, check every 30s)");
    }

    public void stop() {
        if (scheduler != null) scheduler.shutdownNow();
    }

    public void setExpirySeconds(long seconds) { this.expirySeconds = seconds; }

    public void checkExpirations() {
        Instant cutoff = Instant.now().minus(expirySeconds, ChronoUnit.SECONDS);
        Map<String, Cart> allCarts = cartService.getAllCarts();

        for (Map.Entry<String, Cart> entry : allCarts.entrySet()) {
            String userId = entry.getKey();
            Cart cart = entry.getValue();
            boolean anyExpired = false;

            for (CartItem item : cart.getItemList()) {
                if (item.getReservedAt().isBefore(cutoff)) {
                    productService.getProduct(item.getProductId())
                            .releaseReservation(item.getQuantity());
                    anyExpired = true;
                    logger.log(userId, "RESERVATION_EXPIRED",
                            "product=" + item.getProductId() + " qty=" + item.getQuantity());
                    eventBus.publish(new AppEvent(AppEvent.Type.RESERVATION_EXPIRED,
                            item.getProductId(), "user=" + userId + " qty=" + item.getQuantity()));
                    System.out.println("  ⏰ Expired reservation: user=" + userId
                            + " product=" + item.getProductId());
                }
            }
            if (anyExpired) {
                cart.getItemList().removeIf(i -> i.getReservedAt().isBefore(cutoff));
            }
        }
    }

    public void triggerManualExpiry() {
        System.out.println("  Triggering manual expiry check...");
        checkExpirations();
        System.out.println("  ✓ Expiry check complete.");
    }
}
