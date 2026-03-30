package com.ecommerce;

import com.ecommerce.event.AppEvent;
import com.ecommerce.event.EventBus;
import com.ecommerce.fraud.FraudDetectionService;
import com.ecommerce.idempotency.IdempotencyStore;
import com.ecommerce.logging.AuditLogger;
import com.ecommerce.service.*;
import com.ecommerce.util.ConcurrencySimulator;
import com.ecommerce.util.DataSeeder;

public class AppContext {
    public final AuditLogger              auditLogger;
    public final EventBus                 eventBus;
    public final IdempotencyStore         idempotencyStore;
    public final ProductService           productService;
    public final CartService              cartService;
    public final DiscountService          discountService;
    public final PaymentService           paymentService;
    public final OrderService             orderService;
    public final ReservationExpiryService expiryService;
    public final FraudDetectionService    fraudService;
    public final ConcurrencySimulator     concurrencySimulator;
    public String currentUser = "USER_1";

    public AppContext() {
        auditLogger      = new AuditLogger();
        eventBus         = EventBus.getInstance();
        idempotencyStore = new IdempotencyStore();
        productService   = new ProductService(auditLogger);
        cartService      = new CartService(productService, auditLogger, eventBus);
        discountService  = new DiscountService();
        paymentService   = new PaymentService(auditLogger);
        orderService     = new OrderService(productService, cartService, paymentService,
                                            discountService, auditLogger, eventBus, idempotencyStore);
        expiryService    = new ReservationExpiryService(cartService, productService, auditLogger, eventBus);
        fraudService     = new FraudDetectionService(auditLogger, eventBus);
        concurrencySimulator = new ConcurrencySimulator(cartService, auditLogger);
        wireEventListeners();
        DataSeeder.seed(productService);
        expiryService.start();
    }

    private void wireEventListeners() {
        eventBus.subscribe(AppEvent.Type.ORDER_CREATED, event -> {
            try {
                String payload  = event.getPayload();
                String userPart = payload.substring(payload.indexOf('=') + 1, payload.indexOf(' '));
                double total    = Double.parseDouble(payload.substring(payload.lastIndexOf('=') + 1));
                fraudService.checkOrder(userPart, total);
            } catch (Exception ignored) {}
        });
        eventBus.subscribe(AppEvent.Type.INVENTORY_UPDATED, event ->
            auditLogger.log("SYSTEM", "INVENTORY_UPDATED", "source=" + event.getSourceId()));
    }

    public void shutdown() {
        expiryService.stop();
        System.out.println("  Application shut down cleanly.");
    }
}
