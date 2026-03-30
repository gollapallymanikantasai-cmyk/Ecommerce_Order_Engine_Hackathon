package services;

import java.util.LinkedList;
import java.util.Queue;

public class EventService {

    public enum EventType {
        ORDER_CREATED, PAYMENT_SUCCESS, PAYMENT_FAILED, INVENTORY_UPDATED,
        ORDER_CANCELLED, ORDER_SHIPPED, ORDER_DELIVERED, STOCK_LOW
    }

    private static final Queue<String> eventQueue = new LinkedList<>();

    public static synchronized void publish(EventType type, String detail) {
        String event = type + ": " + detail;
        eventQueue.add(event);
        AuditService.log("[EVENT] " + event);
        // Process immediately (sequential — failure stops next)
        processNext();
    }

    private static void processNext() {
        String event = eventQueue.poll();
        if (event != null) {
            System.out.println("  [EventBus] Processing → " + event);
        }
    }

    public static synchronized void printQueue() {
        if (eventQueue.isEmpty()) {
            System.out.println("  Event queue is empty.");
        } else {
            eventQueue.forEach(e -> System.out.println("  → " + e));
        }
    }
}
