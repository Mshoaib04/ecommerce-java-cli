package com.ecommerce.service;

import com.ecommerce.model.*;
import com.ecommerce.event.*;
import com.ecommerce.logging.AuditLogger;
import com.ecommerce.idempotency.IdempotencyStore;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class OrderService {
    private final Map<String, Order> orders = new LinkedHashMap<>();
    private final ProductService productService;
    private final CartService cartService;
    private final PaymentService paymentService;
    private final DiscountService discountService;
    private final AuditLogger logger;
    private final EventBus eventBus;
    private final IdempotencyStore idempotencyStore;
    private final AtomicInteger orderCounter = new AtomicInteger(1000);

    public OrderService(ProductService ps, CartService cs, PaymentService pay,
                        DiscountService ds, AuditLogger logger, EventBus eventBus,
                        IdempotencyStore idempotencyStore) {
        this.productService = ps;
        this.cartService = cs;
        this.paymentService = pay;
        this.discountService = ds;
        this.logger = logger;
        this.eventBus = eventBus;
        this.idempotencyStore = idempotencyStore;
    }

    public Order placeOrder(String userId, String couponCode, String idempotencyKey) {
        // Idempotency check
        if (idempotencyKey != null) {
            String existingOrderId = idempotencyStore.get(idempotencyKey);
            if (existingOrderId != null) {
                System.out.println("  ⚠ Duplicate request detected! Returning existing order: " + existingOrderId);
                return orders.get(existingOrderId);
            }
        }

        Cart cart = cartService.getCart(userId);
        if (cart.isEmpty()) throw new IllegalStateException("Cart is empty for user: " + userId);

        // Step 1: Build order items
        List<OrderItem> orderItems = new ArrayList<>();
        int totalQty = 0;
        double subtotal = 0;

        for (CartItem cartItem : cart.getItemList()) {
            Product p = productService.getProduct(cartItem.getProductId());
            orderItems.add(new OrderItem(p.getId(), p.getName(), cartItem.getQuantity(), p.getPrice()));
            subtotal += p.getPrice() * cartItem.getQuantity();
            totalQty += cartItem.getQuantity();
        }

        // Step 2: Calculate discount
        System.out.println("\n  Calculating discounts...");
        double discount = discountService.calculateDiscount(subtotal, totalQty, couponCode);

        // Step 3: Create order
        String orderId = "ORD-" + orderCounter.incrementAndGet();
        Order order = new Order(orderId, userId, orderItems, subtotal, discount, idempotencyKey);
        orders.put(orderId, order);
        logger.log(userId, "ORDER_CREATED", "orderId=" + orderId + " total=" + order.getTotal());
        eventBus.publish(new AppEvent(AppEvent.Type.ORDER_CREATED, orderId,
                "user=" + userId + " total=" + order.getTotal()));

        // Step 4: Transition to PENDING_PAYMENT
        order.setState(OrderState.PENDING_PAYMENT);

        // Step 5: Process payment
        boolean paid = paymentService.processPayment(orderId, userId, order.getTotal());

        if (!paid) {
            // ROLLBACK
            rollback(order, userId);
            if (idempotencyKey != null) idempotencyStore.remove(idempotencyKey);
            return order;
        }

        // Step 6: Deduct stock (commit)
        for (CartItem cartItem : cart.getItemList()) {
            productService.getProduct(cartItem.getProductId()).deductStock(cartItem.getQuantity());
        }

        // Step 7: Clear cart
        cartService.clearCart(userId);

        // Step 8: Update state
        order.setState(OrderState.PAID);
        logger.log(userId, "PAYMENT_SUCCESS", "orderId=" + orderId);
        eventBus.publish(new AppEvent(AppEvent.Type.PAYMENT_SUCCESS, orderId,
                "user=" + userId + " amount=" + order.getTotal()));
        eventBus.publish(new AppEvent(AppEvent.Type.INVENTORY_UPDATED, orderId, "stock deducted"));

        // Register idempotency key
        if (idempotencyKey != null) idempotencyStore.put(idempotencyKey, orderId);

        System.out.printf("%n  ✓ Order %s placed successfully! Total: $%.2f%n", orderId, order.getTotal());
        return order;
    }

    private void rollback(Order order, String userId) {
        System.out.println("  ↩ Rolling back order " + order.getOrderId() + "...");
        // Release all stock reservations
        for (OrderItem item : order.getItems()) {
            try {
                productService.getProduct(item.getProductId()).releaseReservation(item.getQuantity());
            } catch (Exception ignored) {}
        }
        order.setState(OrderState.FAILED);
        eventBus.publish(new AppEvent(AppEvent.Type.PAYMENT_FAILED, order.getOrderId(),
                "user=" + userId + " rollback complete"));
        logger.log(userId, "ORDER_ROLLBACK", "orderId=" + order.getOrderId());
        System.out.println("  ✓ Rollback complete. Stock reservations released.");
    }

    public void cancelOrder(String orderId, String userId) {
        Order order = getOrder(orderId);
        if (order.getState() == OrderState.CANCELLED)
            throw new IllegalStateException("Order already cancelled");
        if (order.getState() == OrderState.DELIVERED || order.getState() == OrderState.SHIPPED)
            throw new IllegalStateException("Cannot cancel order in state: " + order.getState());

        // Restore stock
        for (OrderItem item : order.getItems()) {
            productService.getProduct(item.getProductId()).restoreStock(item.getQuantity());
        }
        order.setState(OrderState.CANCELLED);
        logger.log(userId, "ORDER_CANCELLED", "orderId=" + orderId);
        eventBus.publish(new AppEvent(AppEvent.Type.ORDER_CANCELLED, orderId, "user=" + userId));
        System.out.println("  ✓ Order " + orderId + " cancelled. Stock restored.");
    }

    public void processReturn(String orderId, String productId, int qty, String userId) {
        Order order = getOrder(orderId);
        if (order.getState() != OrderState.DELIVERED)
            throw new IllegalStateException("Can only return DELIVERED orders");

        OrderItem item = order.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Product not in order"));

        if (qty > item.getQuantity() - item.getReturnedQty())
            throw new IllegalArgumentException("Return qty exceeds available qty");

        item.markReturned(qty);
        productService.getProduct(productId).restoreStock(qty);
        double refund = qty * item.getUnitPrice();
        order.applyRefund(refund);

        logger.log(userId, "RETURN_PROCESSED", "orderId=" + orderId + " product=" + productId
                + " qty=" + qty + " refund=" + refund);
        eventBus.publish(new AppEvent(AppEvent.Type.RETURN_PROCESSED, orderId,
                "product=" + productId + " qty=" + qty + " refund=" + refund));
        System.out.printf("  ✓ Return processed. Refund: $%.2f%n", refund);
    }

    public void advanceOrderState(String orderId, OrderState newState) {
        Order order = getOrder(orderId);
        order.setState(newState);
        logger.log("SYSTEM", "ORDER_STATE_CHANGE",
                "orderId=" + orderId + " newState=" + newState);
        System.out.println("  ✓ Order " + orderId + " → " + newState);
    }

    public Order getOrder(String orderId) {
        Order o = orders.get(orderId);
        if (o == null) throw new NoSuchElementException("Order not found: " + orderId);
        return o;
    }

    public void viewAllOrders() {
        if (orders.isEmpty()) { System.out.println("  No orders found."); return; }
        System.out.println("  " + "-".repeat(90));
        orders.values().forEach(o -> System.out.println("  " + o));
        System.out.println("  " + "-".repeat(90));
    }

    public void viewOrdersByFilter(OrderState state) {
        System.out.println("  Orders with state: " + state);
        orders.values().stream()
                .filter(o -> o.getState() == state)
                .forEach(o -> System.out.println("  " + o));
    }

    public void viewOrderDetail(String orderId) {
        Order o = getOrder(orderId);
        System.out.println("\n  " + "=".repeat(55));
        System.out.println("  Order: " + o.getOrderId() + " | User: " + o.getUserId());
        System.out.println("  State: " + o.getState() + " | Created: " + o.getCreatedAt());
        System.out.println("  Items:");
        o.getItems().forEach(System.out::println);
        System.out.printf("  Subtotal: $%.2f | Discount: $%.2f | Total: $%.2f%n",
                o.getSubtotal(), o.getDiscount(), o.getTotal());
        System.out.println("  " + "=".repeat(55));
    }

    public Map<String, Order> getAllOrders() { return Collections.unmodifiableMap(orders); }
}
