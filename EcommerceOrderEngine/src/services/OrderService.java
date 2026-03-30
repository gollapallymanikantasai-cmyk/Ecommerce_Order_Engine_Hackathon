package services;

import models.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class OrderService {

    private final ConcurrentHashMap<String, Order> orders = new ConcurrentHashMap<>();
    private final AtomicInteger orderCounter = new AtomicInteger(1000);

    // Idempotency: userId -> last placed orderId (prevents duplicate order on rapid click)
    private final ConcurrentHashMap<String, String> pendingOrders = new ConcurrentHashMap<>();

    private final CartService       cartService;
    private final ProductService    productService;
    private final PaymentService    paymentService;
    private final DiscountService   discountService;
    private final FraudDetectionService fraudService;

    public OrderService(CartService cartService, ProductService productService,
                        PaymentService paymentService, DiscountService discountService,
                        FraudDetectionService fraudService) {
        this.cartService     = cartService;
        this.productService  = productService;
        this.paymentService  = paymentService;
        this.discountService = discountService;
        this.fraudService    = fraudService;
    }

    /**
     * Task 5 + 6 + 7: Place order — atomic, with rollback on failure.
     * Idempotency key = userId (prevents duplicate orders).
     */
    public String placeOrder(String userId, String couponCode) {
        // Idempotency check
        if (pendingOrders.containsKey(userId)) {
            return "INFO: Order already being processed for user: " + userId +
                   ". Order ID: " + pendingOrders.get(userId);
        }

        List<CartItem> cart = cartService.getCart(userId);
        if (cart == null || cart.isEmpty())
            return "ERROR: Cart is empty. Add products before placing order.";

        double total    = cartService.getCartTotal(userId);
        double discount = discountService.calculateDiscount(cart, total, couponCode);
        double final_   = total - discount;

        String orderId = "ORD-" + orderCounter.incrementAndGet();
        pendingOrders.put(userId, orderId);

        // Fraud check
        fraudService.checkFraud(userId, final_);

        // Step 1: Create order
        Order order = new Order(orderId, userId, cart, total, discount);
        orders.put(orderId, order);
        order.transitionTo(OrderStatus.PENDING_PAYMENT);
        EventService.publish(EventService.EventType.ORDER_CREATED, orderId);
        AuditService.log("Order CREATED: " + orderId + " for user: " + userId);

        // Step 2: Process payment
        boolean paid = paymentService.processPayment(orderId, final_);

        if (!paid) {
            // ROLLBACK — Task 7
            System.out.println("  [Rollback] Payment failed. Rolling back...");
            rollback(order, cart);
            pendingOrders.remove(userId);
            EventService.publish(EventService.EventType.PAYMENT_FAILED, orderId);
            return "ERROR: Payment failed. Order rolled back. Stock restored.";
        }

        // Step 3: Confirm — deduct stock, clear cart
        for (CartItem item : cart) {
            item.getProduct().confirmSale(item.getQuantity());
        }
        order.transitionTo(OrderStatus.PAID);
        cartService.clearCartAfterOrder(userId);
        pendingOrders.remove(userId);

        EventService.publish(EventService.EventType.PAYMENT_SUCCESS, orderId);
        EventService.publish(EventService.EventType.INVENTORY_UPDATED, "Post-order: " + orderId);
        AuditService.log("Order PAID: " + orderId + " Final:₹" + final_);

        return String.format("SUCCESS: Order %s placed!\n  Total: ₹%.2f | Discount: ₹%.2f | Final: ₹%.2f",
                orderId, total, discount, final_);
    }

    /** Rollback: delete order + restore stock reservations */
    private void rollback(Order order, List<CartItem> cart) {
        order.transitionTo(OrderStatus.FAILED);
        for (CartItem item : cart) {
            item.getProduct().releaseReservation(item.getQuantity());
        }
        AuditService.log("ROLLBACK executed for order: " + order.getOrderId());
    }

    /** Task 12: Cancel order */
    public String cancelOrder(String orderId) {
        Order order = orders.get(orderId);
        if (order == null)  return "ERROR: Order not found.";
        if (order.getStatus() == OrderStatus.CANCELLED)
            return "ERROR: Order already cancelled.";
        if (!order.transitionTo(OrderStatus.CANCELLED))
            return "ERROR: Cannot cancel order in state: " + order.getStatus();

        // Restore stock
        for (CartItem item : order.getItems()) {
            item.getProduct().restoreStock(item.getQuantity());
        }
        EventService.publish(EventService.EventType.ORDER_CANCELLED, orderId);
        AuditService.log("Order CANCELLED: " + orderId);
        return "SUCCESS: Order " + orderId + " cancelled and stock restored.";
    }

    /** Task 13: Return & refund (partial) */
    public String returnProduct(String orderId, String productId, int qty) {
        Order order = orders.get(orderId);
        if (order == null) return "ERROR: Order not found.";
        if (order.getStatus() != OrderStatus.DELIVERED)
            return "ERROR: Can only return DELIVERED orders.";

        for (CartItem item : order.getItems()) {
            if (item.getProduct().getProductId().equals(productId)) {
                if (qty > item.getQuantity())
                    return "ERROR: Return qty exceeds ordered qty.";
                item.getProduct().restoreStock(qty);
                double refund = item.getProduct().getPrice() * qty;
                order.setFinalAmount(order.getFinalAmount() - refund);
                AuditService.log("RETURN: " + productId + " x" + qty +
                                 " for order " + orderId + " refund:₹" + refund);
                return String.format("SUCCESS: Returned %d x %s. Refund: ₹%.2f",
                        qty, item.getProduct().getName(), refund);
            }
        }
        return "ERROR: Product not found in order.";
    }

    /** Task 8: Advance order state */
    public String advanceOrderState(String orderId) {
        Order order = orders.get(orderId);
        if (order == null) return "ERROR: Order not found.";
        OrderStatus current = order.getStatus();
        OrderStatus[] progression = {
            OrderStatus.PENDING_PAYMENT, OrderStatus.PAID,
            OrderStatus.SHIPPED, OrderStatus.DELIVERED
        };
        for (OrderStatus next : progression) {
            if (current.canTransitionTo(next)) {
                order.transitionTo(next);
                AuditService.log("Order " + orderId + " → " + next);
                return "SUCCESS: Order " + orderId + " advanced to " + next;
            }
        }
        return "INFO: Order is in terminal state: " + current;
    }

    public Order getOrder(String orderId) { return orders.get(orderId); }

    public Collection<Order> getAllOrders() { return orders.values(); }

    public List<Order> getOrdersByStatus(OrderStatus status) {
        return orders.values().stream()
                .filter(o -> o.getStatus() == status)
                .collect(Collectors.toList());
    }

    public Order searchById(String orderId) { return orders.get(orderId); }
}
