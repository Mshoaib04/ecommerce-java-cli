package com.ecommerce.cli;

import com.ecommerce.AppContext;
import com.ecommerce.model.OrderState;

import java.util.Scanner;

public class CLIMenu {

    private final AppContext ctx;
    private final Scanner sc;

    public CLIMenu(AppContext ctx) {
        this.ctx = ctx;
        this.sc  = new Scanner(System.in);
    }

    // ─────────────────────────────────────────────────────────────
    //  Main loop
    // ─────────────────────────────────────────────────────────────
    public void run() {
        printBanner();
        boolean running = true;
        while (running) {
            printMenu();
            String choice = prompt("\nEnter choice").trim();
            System.out.println();
            try {
                running = dispatch(choice);
            } catch (Exception e) {
                System.out.println("  ✗ Error: " + e.getMessage());
            }
            pauseIfInteractive();
        }
        ctx.shutdown();
    }

    private boolean dispatch(String choice) {
        switch (choice) {
            // ── Product ──────────────────────────────────────────
            case "1"  -> handleAddProduct();
            case "2"  -> ctx.productService.printAllProducts();
            case "3"  -> handleUpdateStock();
            case "4"  -> ctx.productService.checkLowStock();

            // ── Cart ─────────────────────────────────────────────
            case "5"  -> handleAddToCart();
            case "6"  -> handleRemoveFromCart();
            case "7"  -> handleUpdateCartQty();
            case "8"  -> ctx.cartService.viewCart(ctx.currentUser);

            // ── Order ────────────────────────────────────────────
            case "9"  -> handlePlaceOrder();
            case "10" -> ctx.orderService.viewAllOrders();
            case "11" -> handleViewOrderDetail();
            case "12" -> handleFilterOrders();
            case "13" -> handleCancelOrder();
            case "14" -> handleAdvanceOrderState();
            case "15" -> handleReturnItem();

            // ── Discounts ────────────────────────────────────────
            case "16" -> ctx.discountService.listCoupons();

            // ── User / Session ───────────────────────────────────
            case "17" -> handleSwitchUser();

            // ── Events & Logs ────────────────────────────────────
            case "18" -> ctx.eventBus.printHistory();
            case "19" -> ctx.auditLogger.printAll();
            case "20" -> handleAuditByUser();

            // ── Advanced ─────────────────────────────────────────
            case "21" -> handleConcurrencySimulation();
            case "22" -> handleIdempotencyDemo();
            case "23" -> handleSetPaymentFailureRate();
            case "24" -> handleToggleForceFailMode();
            case "25" -> handleManualReservationExpiry();
            case "26" -> ctx.fraudService.printFlaggedUsers();
            case "27" -> handleClearFraudFlag();

            // ── Exit ─────────────────────────────────────────────
            case "0"  -> { System.out.println("  Goodbye! 👋"); return false; }
            default   -> System.out.println("  ✗ Unknown option: " + choice);
        }
        return true;
    }

    // ─────────────────────────────────────────────────────────────
    //  Handlers
    // ─────────────────────────────────────────────────────────────

    private void handleAddProduct() {
        String id    = prompt("Product ID");
        String name  = prompt("Name");
        double price = Double.parseDouble(prompt("Price"));
        int    stock = Integer.parseInt(prompt("Initial stock"));
        ctx.productService.addProduct(id, name, price, stock);
        System.out.println("  ✓ Product added: " + id);
    }

    private void handleUpdateStock() {
        String id    = prompt("Product ID");
        int newStock = Integer.parseInt(prompt("New stock quantity"));
        ctx.productService.updateStock(id, newStock);
        System.out.println("  ✓ Stock updated.");
    }

    private void handleAddToCart() {
        ctx.productService.printAllProducts();
        String productId = prompt("Product ID");
        int    qty       = Integer.parseInt(prompt("Quantity"));
        ctx.cartService.addToCart(ctx.currentUser, productId, qty);
        System.out.println("  ✓ Added to cart.");
    }

    private void handleRemoveFromCart() {
        ctx.cartService.viewCart(ctx.currentUser);
        String productId = prompt("Product ID to remove");
        ctx.cartService.removeFromCart(ctx.currentUser, productId);
        System.out.println("  ✓ Removed from cart.");
    }

    private void handleUpdateCartQty() {
        ctx.cartService.viewCart(ctx.currentUser);
        String productId = prompt("Product ID");
        int    newQty    = Integer.parseInt(prompt("New quantity (0 to remove)"));
        ctx.cartService.updateQuantity(ctx.currentUser, productId, newQty);
        System.out.println("  ✓ Cart updated.");
    }

    private void handlePlaceOrder() {
        ctx.cartService.viewCart(ctx.currentUser);
        ctx.discountService.listCoupons();
        String coupon        = prompt("Coupon code (or blank)").trim();
        String idempotencyKey = prompt("Idempotency key (or blank for auto)").trim();
        if (idempotencyKey.isEmpty())
            idempotencyKey = "IK-" + ctx.currentUser + "-" + System.currentTimeMillis();

        ctx.orderService.placeOrder(ctx.currentUser,
                coupon.isEmpty() ? null : coupon, idempotencyKey);
    }

    private void handleViewOrderDetail() {
        String orderId = prompt("Order ID");
        ctx.orderService.viewOrderDetail(orderId);
    }

    private void handleFilterOrders() {
        System.out.println("  States: CREATED PENDING_PAYMENT PAID SHIPPED DELIVERED FAILED CANCELLED");
        String stateStr = prompt("Filter by state").toUpperCase().trim();
        OrderState state = OrderState.valueOf(stateStr);
        ctx.orderService.viewOrdersByFilter(state);
    }

    private void handleCancelOrder() {
        ctx.orderService.viewAllOrders();
        String orderId = prompt("Order ID to cancel");
        ctx.orderService.cancelOrder(orderId, ctx.currentUser);
    }

    private void handleAdvanceOrderState() {
        String orderId  = prompt("Order ID");
        System.out.println("  Valid next states: PENDING_PAYMENT PAID SHIPPED DELIVERED FAILED CANCELLED");
        String stateStr = prompt("New state").toUpperCase().trim();
        ctx.orderService.advanceOrderState(orderId, OrderState.valueOf(stateStr));
    }

    private void handleReturnItem() {
        String orderId   = prompt("Order ID");
        ctx.orderService.viewOrderDetail(orderId);
        String productId = prompt("Product ID to return");
        int    qty       = Integer.parseInt(prompt("Quantity to return"));
        ctx.orderService.processReturn(orderId, productId, qty, ctx.currentUser);
    }

    private void handleSwitchUser() {
        System.out.printf("  Current user: %s%n", ctx.currentUser);
        System.out.println("  Demo users: USER_1  USER_2  USER_3  ADMIN");
        ctx.currentUser = prompt("Switch to user");
        System.out.println("  ✓ Switched to: " + ctx.currentUser);
    }

    private void handleAuditByUser() {
        String userId = prompt("User ID (or blank for current)").trim();
        if (userId.isEmpty()) userId = ctx.currentUser;
        ctx.auditLogger.printByUser(userId);
    }

    private void handleConcurrencySimulation() {
        ctx.productService.printAllProducts();
        String productId = prompt("Product ID for simulation");
        int    qty       = Integer.parseInt(prompt("Qty each user tries to grab"));
        int    numUsers  = Integer.parseInt(prompt("Number of concurrent users (2-10)"));
        numUsers = Math.min(10, Math.max(2, numUsers));
        String[] users = new String[numUsers];
        for (int i = 0; i < numUsers; i++) users[i] = "SIM_USER_" + (i + 1);
        ctx.concurrencySimulator.simulate(productId, qty, users);
    }

    private void handleIdempotencyDemo() {
        System.out.println("  Idempotency demo: placing 3 orders with SAME key.");
        ctx.cartService.addToCart(ctx.currentUser, "P002", 1);
        String key = "IDEM-DEMO-" + System.currentTimeMillis();
        for (int i = 1; i <= 3; i++) {
            System.out.println("\n  --- Attempt " + i + " ---");
            ctx.orderService.placeOrder(ctx.currentUser, null, key);
        }
    }

    private void handleSetPaymentFailureRate() {
        double current = ctx.paymentService.getFailureRate();
        System.out.printf("  Current failure rate: %.0f%%%n", current * 100);
        double rate = Double.parseDouble(prompt("New rate 0.0–1.0 (e.g. 0.5 = 50%)"));
        ctx.paymentService.setFailureRate(rate);
    }

    private void handleToggleForceFailMode() {
        System.out.println("  Force-fail causes ALL payments to fail (for testing rollback).");
        String yn = prompt("Enable force-fail? (y/n)").trim().toLowerCase();
        ctx.paymentService.setForceFailMode(yn.equals("y"));
    }

    private void handleManualReservationExpiry() {
        long secs = Long.parseLong(prompt("Set expiry TTL in seconds (e.g. 1 to expire everything)"));
        ctx.expiryService.setExpirySeconds(secs);
        ctx.expiryService.triggerManualExpiry();
    }

    private void handleClearFraudFlag() {
        ctx.fraudService.printFlaggedUsers();
        String userId = prompt("User ID to clear");
        ctx.fraudService.clearFlag(userId);
    }

    // ─────────────────────────────────────────────────────────────
    //  Helpers
    // ─────────────────────────────────────────────────────────────

    private String prompt(String label) {
        System.out.printf("  ► %s: ", label);
        return sc.nextLine();
    }

    private void pauseIfInteractive() {
        // no-op in tests; in interactive mode just loops
    }

    private void printBanner() {
        System.out.println();
        System.out.println("  ╔══════════════════════════════════════════════════════╗");
        System.out.println("  ║    🛒  Distributed E-Commerce Order Engine  v1.0     ║");
        System.out.println("  ║         Java CLI — In-Memory — SOLID Design          ║");
        System.out.println("  ╚══════════════════════════════════════════════════════╝");
        System.out.printf("  Current user: %s%n", ctx.currentUser);
    }

    private void printMenu() {
        System.out.println();
        System.out.println("  ┌─── PRODUCT ─────────────────────────────────────────┐");
        System.out.println("  │  1. Add Product       2. View All Products            │");
        System.out.println("  │  3. Update Stock      4. Check Low-Stock Alerts       │");
        System.out.println("  ├─── CART ────────────────────────────────────────────┤");
        System.out.println("  │  5. Add to Cart       6. Remove from Cart            │");
        System.out.println("  │  7. Update Qty        8. View My Cart                │");
        System.out.println("  ├─── ORDER ───────────────────────────────────────────┤");
        System.out.println("  │  9. Place Order      10. View All Orders             │");
        System.out.println("  │ 11. Order Detail     12. Filter Orders by State      │");
        System.out.println("  │ 13. Cancel Order     14. Advance Order State         │");
        System.out.println("  │ 15. Return Item                                       │");
        System.out.println("  ├─── DISCOUNTS / SESSION ────────────────────────────┤");
        System.out.println("  │ 16. List Coupons     17. Switch User                 │");
        System.out.println("  ├─── EVENTS & LOGS ──────────────────────────────────┤");
        System.out.println("  │ 18. Event History    19. Full Audit Log              │");
        System.out.println("  │ 20. Audit by User                                    │");
        System.out.println("  ├─── ADVANCED / TESTING ─────────────────────────────┤");
        System.out.println("  │ 21. Concurrency Sim  22. Idempotency Demo            │");
        System.out.println("  │ 23. Payment Fail %   24. Toggle Force-Fail           │");
        System.out.println("  │ 25. Expire Reserv.   26. Fraud Flags                 │");
        System.out.println("  │ 27. Clear Fraud Flag                                  │");
        System.out.println("  ├─────────────────────────────────────────────────────┤");
        System.out.println("  │  0. Exit                                              │");
        System.out.println("  └─────────────────────────────────────────────────────┘");
        System.out.printf("  Active user: %s%n", ctx.currentUser);
    }
}
