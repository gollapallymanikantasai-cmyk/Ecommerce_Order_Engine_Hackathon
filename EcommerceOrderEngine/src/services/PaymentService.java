package services;

import java.util.Random;

public class PaymentService {

    private static boolean failureMode = false;
    private final Random random = new Random();

    public boolean processPayment(String orderId, double amount) {
        System.out.println("  [Payment] Processing payment of ₹" + String.format("%.2f", amount) +
                           " for order " + orderId + "...");

        if (failureMode) {
            // In failure injection mode, randomly fail
            boolean fail = random.nextBoolean();
            if (fail) {
                System.out.println("  [Payment] FAILURE INJECTED — Payment failed!");
                AuditService.log("Payment FAILED (injected) for order: " + orderId);
                return false;
            }
        }

        // Simulate ~30% natural failure rate
        if (random.nextInt(10) < 3) {
            System.out.println("  [Payment] Payment FAILED (simulated).");
            AuditService.log("Payment FAILED for order: " + orderId);
            return false;
        }

        System.out.println("  [Payment] Payment SUCCESSFUL.");
        AuditService.log("Payment SUCCESS for order: " + orderId + " amount:₹" + amount);
        return true;
    }

    public static void setFailureMode(boolean mode) {
        failureMode = mode;
        System.out.println("  [FailureInjection] Payment failure mode: " + (mode ? "ON" : "OFF"));
    }

    public static boolean isFailureMode() { return failureMode; }
}
