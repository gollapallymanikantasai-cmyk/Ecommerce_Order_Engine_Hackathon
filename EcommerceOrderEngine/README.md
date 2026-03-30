# Distributed E-Commerce Order Engine

## Project Overview
A robust, menu-driven CLI application simulating a real-world e-commerce backend engine built in Java. Implements concurrency control, transaction rollback, event-driven architecture, and microservice-style modular design.

---

## Features Implemented

| Task | Feature | Status |
|------|---------|--------|
| 1  | Product Management (add, update stock, view, unique IDs) | ✅ |
| 2  | Multi-User Cart System (add, remove, update qty) | ✅ |
| 3  | Real-Time Stock Reservation (reserve on add, release on remove) | ✅ |
| 4  | Concurrency Simulation (thread-safe, logical locking) | ✅ |
| 5  | Order Placement Engine (atomic: validate→lock→create→clear) | ✅ |
| 6  | Payment Simulation (success/failure with ~30% random fail) | ✅ |
| 7  | Transaction Rollback (stock restored if payment fails) | ✅ |
| 8  | Order State Machine (CREATED→PENDING_PAYMENT→PAID→SHIPPED→DELIVERED) | ✅ |
| 9  | Discount & Coupon Engine (10% on >₹1000, bulk 5%, SAVE10, FLAT200) | ✅ |
| 10 | Inventory Alert System (low stock ≤5, block if stock=0) | ✅ |
| 11 | Order Management (view all, filter by status/ID) | ✅ |
| 12 | Order Cancellation Engine (restore stock, edge cases handled) | ✅ |
| 13 | Return & Refund System (partial return, stock restore, refund) | ✅ |
| 14 | Event-Driven System (ORDER_CREATED, PAYMENT_SUCCESS, etc.) | ✅ |
| 16 | Audit Logging System (immutable timestamped logs) | ✅ |
| 17 | Fraud Detection (3 orders/min → flag, high-value → suspicious) | ✅ |
| 18 | Failure Injection System (toggle random failures on/off) | ✅ |
| 19 | Idempotency Handling (prevents duplicate orders) | ✅ |
| 20 | Microservice Simulation (ProductService, CartService, OrderService, PaymentService) | ✅ |

---

## Project Structure
```
EcommerceOrderEngine/
├── src/
│   ├── Main.java
│   ├── cli/
│   │   └── CLI.java               ← Menu-driven interface
│   ├── models/
│   │   ├── Product.java
│   │   ├── CartItem.java
│   │   ├── Order.java
│   │   ├── OrderStatus.java
│   │   └── AuditLog.java
│   └── services/
│       ├── ProductService.java
│       ├── CartService.java
│       ├── OrderService.java
│       ├── PaymentService.java
│       ├── DiscountService.java
│       ├── AuditService.java
│       ├── EventService.java
│       ├── FraudDetectionService.java
│       └── ConcurrencySimulator.java
├── .project
├── .classpath
└── README.md
```

---

## Design Approach
- **Microservice Architecture**: Each domain (product, cart, order, payment) is a separate service with clear boundaries and no tight coupling.
- **Concurrency Safety**: `ConcurrentHashMap` for all shared state. `synchronized` blocks on `Product` for atomic stock operations. `CountDownLatch` to fire all concurrent threads simultaneously in simulation.
- **Transaction Rollback**: Order placement is a multi-step atomic operation. On any failure (payment), all previous steps are undone (stock restored, order marked FAILED).
- **State Machine**: `OrderStatus.canTransitionTo()` enforces valid lifecycle transitions. Invalid transitions are blocked.
- **Idempotency**: A `pendingOrders` map tracks in-flight orders per user to prevent duplicate placement.
- **Event-Driven**: An in-memory event queue fires domain events (ORDER_CREATED, PAYMENT_SUCCESS, etc.) sequentially.

---

## Assumptions
- Single JVM / in-memory storage (no database)
- Payment failure is simulated (~30% random fail, or 50% in failure injection mode)
- Inventory Reservation Expiry (Task 15) — expiry is simulated when user removes item from cart
- One coupon per order

---

## How to Run in Eclipse

1. **Import the project:**
   - Open Eclipse → `File` → `Import` → `Existing Projects into Workspace`
   - Select the `EcommerceOrderEngine` folder

2. **Run:**
   - Right-click `Main.java` → `Run As` → `Java Application`
   - Use the **Console** tab to interact with the CLI menu

3. **Requirements:** Java 8 or higher (no external libraries needed)
