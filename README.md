# 🛒 Distributed E-Commerce Order Engine — Java CLI

A complete, production-style Java CLI application demonstrating distributed
system patterns, SOLID OOP design, and concurrent programming — all in-memory.

---

## 📁 Folder Structure

```
ecommerce/
├── build.sh                          ← Compile script (bash)
├── run.sh                            ← Run script
├── pom.xml                           ← Maven build file
└── src/main/java/com/ecommerce/
    ├── Main.java                     ← Entry point
    ├── AppContext.java               ← Dependency injection / service wiring
    │
    ├── model/                        ← Pure domain objects (no business logic)
    │   ├── Product.java              ← Stock + ReentrantLock per product
    │   ├── Cart.java                 ← Per-user cart container
    │   ├── CartItem.java             ← Item + reservation timestamp
    │   ├── Order.java                ← Order with state machine
    │   ├── OrderItem.java            ← Line item with return tracking
    │   ├── OrderState.java           ← Enum state machine (valid transitions)
    │   └── AuditLog.java             ← Immutable log entry
    │
    ├── service/                      ← Business logic layer (microservice-style)
    │   ├── ProductService.java       ← CRUD, stock management, low-stock alerts
    │   ├── CartService.java          ← Multi-user cart + real-time reservation
    │   ├── OrderService.java         ← Atomic order placement + rollback
    │   ├── PaymentService.java       ← Simulated payment + failure injection
    │   ├── DiscountService.java      ← Rule engine + coupon system
    │   └── ReservationExpiryService  ← Background thread: expire stale carts
    │
    ├── event/                        ← Event-driven layer
    │   ├── AppEvent.java             ← Typed event (ORDER_CREATED, etc.)
    │   └── EventBus.java             ← In-memory pub/sub queue
    │
    ├── fraud/
    │   └── FraudDetectionService     ← Velocity check + high-value detection
    │
    ├── logging/
    │   └── AuditLogger.java          ← Thread-safe, immutable audit trail
    │
    ├── idempotency/
    │   └── IdempotencyStore.java     ← Dedup map for repeat order submissions
    │
    ├── util/
    │   ├── ConcurrencySimulator.java ← Multi-thread race condition demo
    │   └── DataSeeder.java           ← Demo product data
    │
    └── cli/
        └── CLIMenu.java              ← Full interactive menu (27 options)
```

---

## 🏗 High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                        CLI Layer (CLIMenu)                           │
│  User input → dispatches to domain services                         │
└──────────────────────────┬──────────────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────────────┐
│                    Application Context (AppContext)                  │
│  Wires all services; simulates a microservice registry              │
└──┬──────────┬──────────┬──────────┬──────────┬──────────┬───────────┘
   │          │          │          │          │          │
   ▼          ▼          ▼          ▼          ▼          ▼
Product    Cart       Order     Payment   Discount  Reservation
Service    Service    Service   Service   Service   ExpiryService
   │          │          │                              │
   └──────────┴──────────┴──────────────────────────────┘
                           │
              ┌────────────▼────────────┐
              │       EventBus          │ ← Pub/Sub queue
              │  (ORDER_CREATED, etc.)  │
              └────────────┬────────────┘
                           │ subscribers
              ┌────────────┼────────────┐
              ▼            ▼            ▼
         AuditLogger  FraudService  (future handlers)
```

---

## 📐 Class Diagram (Text)

```
Product
  - id: String
  - name: String
  - price: double
  - stock: int
  - reservedStock: int
  - lock: ReentrantLock
  + reserve(qty): boolean        ← thread-safe
  + releaseReservation(qty): void
  + deductStock(qty): void       ← on payment success
  + restoreStock(qty): void      ← on cancel/return

Cart
  - userId: String
  - items: Map<String, CartItem>

CartItem
  - productId: String
  - quantity: int
  - reservedAt: Instant          ← for expiry checking

Order
  - orderId: String
  - userId: String
  - items: List<OrderItem>
  - subtotal / discount / total: double
  - state: OrderState            ← state machine
  - idempotencyKey: String

OrderState (enum with transitions)
  CREATED → PENDING_PAYMENT → PAID → SHIPPED → DELIVERED
                           ↘ FAILED
  Any → CANCELLED (if allowed)

OrderItem
  - productId, productName: String
  - quantity, returnedQty: int
  - unitPrice: double
  - returned: boolean

AuditLog (immutable final class)
  - timestamp, userId, action, details: String

AppEvent
  - type: Type (enum 12 types)
  - sourceId, payload: String
  - occurredAt: Instant
```

---

## 🔒 Concurrency & Locking Design

Each `Product` owns a `ReentrantLock`. The lock is acquired/released in:

| Operation           | Lock held by     |
|---------------------|------------------|
| `reserve(qty)`      | Product.lock     |
| `releaseReservation`| Product.lock     |
| `deductStock`       | Product.lock     |
| `restoreStock`      | Product.lock     |

This ensures two threads racing for the last 5 units cannot both succeed —
only one will see `availableStock >= qty` inside the lock.

**CartService** calls `product.reserve()` atomically before writing to the Cart,
so even with 100 concurrent users, stock integrity is guaranteed.

---

## 🔄 Order Placement Flow

```
addToCart()
    └─ product.reserve(qty)          ← stock locked immediately

placeOrder()
    ├─ 1. validate cart (not empty)
    ├─ 2. build OrderItems
    ├─ 3. calculateDiscount()        ← rules + coupon
    ├─ 4. create Order (CREATED)
    ├─ 5. transition → PENDING_PAYMENT
    ├─ 6. paymentService.processPayment()
    │       ├─ SUCCESS:
    │       │   ├─ product.deductStock() for all items
    │       │   ├─ cartService.clearCart()
    │       │   ├─ order → PAID
    │       │   └─ publish PAYMENT_SUCCESS event
    │       └─ FAILURE:
    │           ├─ product.releaseReservation() for all items  ← ROLLBACK
    │           ├─ order → FAILED
    │           └─ publish PAYMENT_FAILED event
    └─ 7. register idempotency key
```

---

## 🧪 Sample CLI Run

```
  ╔══════════════════════════════════════════════════════╗
  ║    🛒  Distributed E-Commerce Order Engine  v1.0     ║
  ╚══════════════════════════════════════════════════════╝
  Seeding demo data...
  ✓ 8 products seeded.
  ✓ Reservation expiry service started (TTL=300s, check every 30s)
  Active user: USER_1

  ┌─── PRODUCT ──────────────────────────────────────────┐
  │  1. Add Product       2. View All Products            │
  ...
  └──────────────────────────────────────────────────────┘

  ► Enter choice: 2

  ID         Name                 Price     Stock  Reserved Available
  ──────────────────────────────────────────────────────────────────
  [P001] Laptop Pro 15         $1299.99 Stock: 10   Reserved: 0    Available: 10
  [P002] Wireless Mouse        $29.99   Stock: 50   Reserved: 0    Available: 50
  [P006] Webcam HD             $79.99   Stock: 3    Reserved: 0    Available: 3
  ⚠ LOW STOCK: Webcam HD only 3 left!

  ► Enter choice: 5
  ► Product ID: P001
  ► Quantity: 2
  [LOG] [2025-03-30T...] USER_1     CART_ADD              product=P001 qty=2
  [EVENT] ... STOCK_RESERVED | P001 | user=USER_1 qty=2
  ✓ Added to cart.

  ► Enter choice: 9
  ► Coupon code (or blank): SAVE10
  ► Idempotency key: ORDER-001

  Calculating discounts...
  ✓ Order >$1000 discount: -$259.998 (10%)
  ✓ Coupon SAVE10: -$259.998 (10%)
  [LOG] USER_1  ORDER_CREATED  orderId=ORD-1001 total=2079.984
  [EVENT] ORDER_CREATED | ORD-1001 | user=USER_1 total=2079.984
  Processing payment of $2079.98 for order ORD-1001...
  ✓ Payment SUCCESSFUL!
  [LOG] USER_1  PAYMENT_SUCCESS  orderId=ORD-1001
  [EVENT] PAYMENT_SUCCESS | ORD-1001 | user=USER_1 amount=2079.984
  [EVENT] INVENTORY_UPDATED | ORD-1001 | stock deducted
  ✓ Order ORD-1001 placed successfully! Total: $2079.98

--- CONCURRENCY SIMULATION (option 21) ---
  Product: P005  Qty/user: 5  Users: 3
  ✓ SIM_USER_1 SUCCEEDED reserving 5 units
  ✗ SIM_USER_2 FAILED: Insufficient stock for Monitor 4K 27". Available: 0
  ✗ SIM_USER_3 FAILED: Insufficient stock for Monitor 4K 27". Available: 0
  Result → SUCCESS: 1  FAILED: 2

--- IDEMPOTENCY DEMO (option 22) ---
  --- Attempt 1 ---
  ✓ Order ORD-1002 placed successfully!
  --- Attempt 2 ---
  ⚠ Duplicate request detected! Returning existing order: ORD-1002
  --- Attempt 3 ---
  ⚠ Duplicate request detected! Returning existing order: ORD-1002

--- ROLLBACK DEMO (option 24 + 9) ---
  Force-fail mode: ON
  Processing payment of $59.98 for order ORD-1003...
  ✗ Payment FAILED!
  ↩ Rolling back order ORD-1003...
  ✓ Rollback complete. Stock reservations released.
```

---

## 🚀 How to Build & Run

### Prerequisites
- Java 17 or higher
- (Optional) Maven 3.8+

### With plain javac
```bash
chmod +x build.sh run.sh
./build.sh
./run.sh
```

### With Maven
```bash
mvn package
java -jar target/order-engine.jar
```

---

## ✅ Features Checklist

| # | Feature                          | Implementation                                    |
|---|----------------------------------|---------------------------------------------------|
| 1 | Product Management               | ProductService — HashMap, unique IDs, no neg stock |
| 2 | Multi-user Cart                  | CartService — Map<userId, Cart>                   |
| 3 | Real-time Stock Reservation      | Product.reserve() with ReentrantLock              |
| 4 | Concurrency Handling             | ReentrantLock per product + CountDownLatch demo   |
| 5 | Atomic Order Placement           | OrderService.placeOrder() — all-or-nothing        |
| 6 | Payment Simulation               | PaymentService — configurable failure rate        |
| 7 | Transaction Rollback             | rollback() releases all reservations on failure   |
| 8 | Order State Machine              | OrderState enum — validates every transition      |
| 9 | Discount & Coupon Engine         | DiscountService — rules + percent/flat coupons    |
|10 | Inventory Alerts                 | ProductService.checkLowStock() — threshold=3      |
|11 | Order Management                 | viewAll, filter by state, detail view             |
|12 | Order Cancellation               | cancelOrder() — restores stock, validates state   |
|13 | Return & Refund                  | processReturn() — partial qty, refunds total      |
|14 | Event-Driven System              | EventBus pub/sub — 12 event types                 |
|15 | Reservation Expiry               | ScheduledExecutorService daemon thread            |
|16 | Audit Logging                    | AuditLogger — immutable AuditLog records          |
|17 | Fraud Detection                  | Velocity check + high-value threshold             |
|18 | Failure Injection                | PaymentService.setForceFailMode(true)             |
|19 | Idempotency                      | IdempotencyStore — dedup by client key            |
|20 | Microservice-style Structure     | Separate packages per domain, EventBus comms      |
|21 | CLI Menu                         | 27-option interactive menu                        |
