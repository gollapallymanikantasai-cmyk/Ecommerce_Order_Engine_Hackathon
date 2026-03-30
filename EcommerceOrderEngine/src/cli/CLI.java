package cli;

import models.*;
import services.*;

import java.util.*;

public class CLI {

    private final Scanner sc = new Scanner(System.in);

    // Services (Microservice-style separation)
    private final ProductService        productService   = new ProductService();
    private final CartService           cartService      = new CartService(productService);
    private final PaymentService        paymentService   = new PaymentService();
    private final DiscountService       discountService  = new DiscountService();
    private final FraudDetectionService fraudService     = new FraudDetectionService();
    private final OrderService          orderService     = new OrderService(
            cartService, productService, paymentService, discountService, fraudService);
    private final ConcurrencySimulator  concurrencySimulator =
            new ConcurrencySimulator(cartService, orderService, productService);

    private String currentUserId = "USER_1";

    public void run() {
        seedData();
        System.out.println("\n╔══════════════════════════════════════════════╗");
        System.out.println("║   Distributed E-Commerce Order Engine  🛒    ║");
        System.out.println("╚══════════════════════════════════════════════╝");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter choice: ");
            System.out.println();
            switch (choice) {
                case 1:  addProduct();           break;
                case 2:  viewProducts();         break;
                case 3:  addToCart();            break;
                case 4:  removeFromCart();       break;
                case 5:  viewCart();             break;
                case 6:  applyCoupon();          break;
                case 7:  placeOrder();           break;
                case 8:  cancelOrder();          break;
                case 9:  viewOrders();           break;
                case 10: lowStockAlert();        break;
                case 11: returnProduct();        break;
                case 12: simulateConcurrency();  break;
                case 13: viewLogs();             break;
                case 14: triggerFailureMode();   break;
                case 15: switchUser();           break;
                case 16: advanceOrderState();    break;
                case 0:  running = false;
                         System.out.println("Goodbye! 👋"); break;
                default: System.out.println("Invalid option. Try again.");
            }
        }
        sc.close();
    }

    // ─────────────────── MENU ───────────────────
    private void printMenu() {
        System.out.println("\n╔══════════════════════════════════════════╗");
        System.out.printf ("║  Current User: %-26s║%n", currentUserId);
        System.out.println("╠══════════════════════════════════════════╣");
        System.out.println("║  1.  Add Product                         ║");
        System.out.println("║  2.  View Products                       ║");
        System.out.println("║  3.  Add to Cart                         ║");
        System.out.println("║  4.  Remove from Cart                    ║");
        System.out.println("║  5.  View Cart                           ║");
        System.out.println("║  6.  Apply Coupon & Preview Total        ║");
        System.out.println("║  7.  Place Order                         ║");
        System.out.println("║  8.  Cancel Order                        ║");
        System.out.println("║  9.  View Orders                         ║");
        System.out.println("║  10. Low Stock Alert                     ║");
        System.out.println("║  11. Return Product                      ║");
        System.out.println("║  12. Simulate Concurrent Users           ║");
        System.out.println("║  13. View Audit Logs                     ║");
        System.out.println("║  14. Trigger Failure Mode                ║");
        System.out.println("║  15. Switch User                         ║");
        System.out.println("║  16. Advance Order State                 ║");
        System.out.println("║  0.  Exit                                ║");
        System.out.println("╚══════════════════════════════════════════╝");
    }

    // ─────────────────── HANDLERS ───────────────────

    private void addProduct() {
        System.out.println("=== Add Product ===");
        String id    = readString("Product ID: ");
        String name  = readString("Name: ");
        double price = readDouble("Price (₹): ");
        int stock    = readInt("Stock: ");
        System.out.println(productService.addProduct(id, name, price, stock));
    }

    private void viewProducts() {
        System.out.println("=== All Products ===");
        Collection<Product> all = productService.getAllProducts();
        if (all.isEmpty()) { System.out.println("No products found."); return; }
        all.forEach(System.out::println);
    }

    private void addToCart() {
        System.out.println("=== Add to Cart ===");
        String pid = readString("Product ID: ");
        int qty    = readInt("Quantity: ");
        System.out.println(cartService.addToCart(currentUserId, pid, qty));
    }

    private void removeFromCart() {
        System.out.println("=== Remove from Cart ===");
        String pid = readString("Product ID to remove: ");
        System.out.println(cartService.removeFromCart(currentUserId, pid));
    }

    private void viewCart() {
        System.out.println("=== Cart for " + currentUserId + " ===");
        List<CartItem> items = cartService.getCart(currentUserId);
        if (items.isEmpty()) { System.out.println("Cart is empty."); return; }
        items.forEach(i -> System.out.println("  " + i));
        System.out.printf("  ─────────────────────────────%n");
        System.out.printf("  Total: ₹%.2f%n", cartService.getCartTotal(currentUserId));
    }

    private void applyCoupon() {
        System.out.println("=== Coupon Preview ===");
        System.out.println("  Available coupons: SAVE10 (10% off) | FLAT200 (₹200 off)");
        String code = readString("Enter coupon code (or NONE): ");
        String coupon = code.equalsIgnoreCase("NONE") ? null : code;

        List<CartItem> items = cartService.getCart(currentUserId);
        double total    = cartService.getCartTotal(currentUserId);
        double discount = discountService.calculateDiscount(items, total, coupon);
        System.out.printf("  Cart Total:  ₹%.2f%n", total);
        System.out.printf("  Discount:    ₹%.2f%n", discount);
        System.out.printf("  Final:       ₹%.2f%n", total - discount);
    }

    private String lastCoupon = null;

    private void placeOrder() {
        System.out.println("=== Place Order ===");
        String code = readString("Coupon code (or NONE): ");
        lastCoupon  = code.equalsIgnoreCase("NONE") ? null : code;
        System.out.println(orderService.placeOrder(currentUserId, lastCoupon));
    }

    private void cancelOrder() {
        System.out.println("=== Cancel Order ===");
        String oid = readString("Order ID: ");
        System.out.println(orderService.cancelOrder(oid));
    }

    private void viewOrders() {
        System.out.println("=== Orders ===");
        System.out.println("  Filter: 1=All  2=By Status  3=By ID");
        int f = readInt("Choice: ");
        if (f == 1) {
            Collection<Order> all = orderService.getAllOrders();
            if (all.isEmpty()) { System.out.println("No orders."); return; }
            all.forEach(o -> System.out.println("  " + o));
        } else if (f == 2) {
            System.out.println("  States: CREATED, PENDING_PAYMENT, PAID, SHIPPED, DELIVERED, FAILED, CANCELLED");
            String s = readString("Status: ").toUpperCase();
            try {
                OrderStatus status = OrderStatus.valueOf(s);
                orderService.getOrdersByStatus(status).forEach(o -> System.out.println("  " + o));
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid status.");
            }
        } else if (f == 3) {
            String oid = readString("Order ID: ");
            Order o = orderService.searchById(oid);
            System.out.println(o == null ? "Not found." : "  " + o);
        }
    }

    private void lowStockAlert() {
        System.out.println("=== Low Stock Alert (stock ≤ 5) ===");
        boolean found = false;
        for (Product p : productService.getAllProducts()) {
            if (p.isLowStock()) {
                System.out.println("  ⚠ " + p);
                found = true;
            }
        }
        if (!found) System.out.println("  All products have sufficient stock.");
    }

    private void returnProduct() {
        System.out.println("=== Return Product ===");
        String oid = readString("Order ID: ");
        String pid = readString("Product ID: ");
        int qty    = readInt("Quantity to return: ");
        System.out.println(orderService.returnProduct(oid, pid, qty));
    }

    private void simulateConcurrency() {
        System.out.println("=== Concurrency Simulation ===");
        String pid   = readString("Product ID: ");
        int users    = readInt("Number of concurrent users: ");
        int qty      = readInt("Quantity each user tries to add: ");
        concurrencySimulator.simulate(pid, users, qty);
    }

    private void viewLogs() {
        System.out.println("=== Audit Logs ===");
        AuditService.printAll();
    }

    private void triggerFailureMode() {
        System.out.println("=== Failure Injection ===");
        System.out.println("  Failure mode currently: " +
                (PaymentService.isFailureMode() ? "ON" : "OFF"));
        int choice = readInt("  1 = Turn ON  |  2 = Turn OFF: ");
        PaymentService.setFailureMode(choice == 1);
    }

    private void switchUser() {
        System.out.println("=== Switch User ===");
        currentUserId = readString("Enter User ID: ");
        System.out.println("Switched to user: " + currentUserId);
    }

    private void advanceOrderState() {
        System.out.println("=== Advance Order State ===");
        String oid = readString("Order ID: ");
        System.out.println(orderService.advanceOrderState(oid));
    }

    // ─────────────────── SEED DATA ───────────────────
    private void seedData() {
        productService.addProduct("P001", "Laptop",       45000, 10);
        productService.addProduct("P002", "Phone",        15000, 5);
        productService.addProduct("P003", "Headphones",   2500,  20);
        productService.addProduct("P004", "Mouse",        800,   3);
        productService.addProduct("P005", "USB Hub",      500,   0);
        System.out.println("[System] Sample products loaded.");
    }

    // ─────────────────── INPUT HELPERS ───────────────────
    private String readString(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int val = Integer.parseInt(sc.nextLine().trim());
                return val;
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a valid number.");
            }
        }
    }

    private double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Double.parseDouble(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a valid number.");
            }
        }
    }
}
