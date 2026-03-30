package services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class FraudDetectionService {

    private static final int    ORDER_LIMIT_PER_MINUTE  = 3;
    private static final double HIGH_VALUE_THRESHOLD    = 50000.0;

    // userId -> list of order timestamps
    private final Map<String, List<LocalDateTime>> orderTimestamps = new ConcurrentHashMap<>();
    private final Map<String, Boolean> flaggedUsers = new ConcurrentHashMap<>();

    public boolean checkFraud(String userId, double orderAmount) {
        boolean fraud = false;

        // Rule 1: 3+ orders in 1 minute
        orderTimestamps.putIfAbsent(userId, new ArrayList<>());
        List<LocalDateTime> times = orderTimestamps.get(userId);
        synchronized (times) {
            LocalDateTime now = LocalDateTime.now();
            times.removeIf(t -> t.isBefore(now.minusMinutes(1)));
            times.add(now);
            if (times.size() >= ORDER_LIMIT_PER_MINUTE) {
                System.out.println("  [Fraud] ALERT: " + userId + " placed " +
                                   times.size() + " orders in 1 minute!");
                AuditService.log("[FRAUD] User " + userId + " flagged: too many orders per minute.");
                flaggedUsers.put(userId, true);
                fraud = true;
            }
        }

        // Rule 2: High-value order
        if (orderAmount > HIGH_VALUE_THRESHOLD) {
            System.out.println("  [Fraud] ALERT: High-value order ₹" + orderAmount +
                               " by " + userId + " marked suspicious.");
            AuditService.log("[FRAUD] User " + userId + " flagged: high-value order ₹" + orderAmount);
            flaggedUsers.put(userId, true);
            fraud = true;
        }

        return fraud;
    }

    public boolean isFlagged(String userId) {
        return flaggedUsers.getOrDefault(userId, false);
    }
}
