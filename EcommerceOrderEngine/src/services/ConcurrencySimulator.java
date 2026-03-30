package services;

import models.Product;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ConcurrencySimulator {

    private final CartService    cartService;
    private final OrderService   orderService;
    private final ProductService productService;

    public ConcurrencySimulator(CartService cartService, OrderService orderService,
                                ProductService productService) {
        this.cartService    = cartService;
        this.orderService   = orderService;
        this.productService = productService;
    }

    /**
     * Simulates N users trying to add the same product simultaneously.
     * Only users where stock is available succeed — others are rejected.
     */
    public void simulate(String productId, int usersCount, int qtyEach) {
        Product product = productService.getProduct(productId);
        if (product == null) {
            System.out.println("ERROR: Product not found.");
            return;
        }

        System.out.println("\n  [Concurrency] Simulating " + usersCount +
                           " users each trying to add " + qtyEach +
                           " units of '" + product.getName() + "'");
        System.out.println("  Available stock: " + product.getAvailableStock());
        System.out.println("  ------------------------------------------");

        ExecutorService executor = Executors.newFixedThreadPool(usersCount);
        CountDownLatch latch = new CountDownLatch(1); // All start at same time

        for (int i = 1; i <= usersCount; i++) {
            final String userId = "SIM_USER_" + i;
            executor.submit(() -> {
                try {
                    latch.await(); // Wait for signal
                    String result = cartService.addToCart(userId, productId, qtyEach);
                    System.out.println("  [" + userId + "] " + result);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        latch.countDown(); // Fire all threads simultaneously
        executor.shutdown();
        try {
            executor.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("  ------------------------------------------");
        System.out.println("  Remaining available stock: " + product.getAvailableStock());
        AuditService.log("Concurrency simulation: product=" + productId +
                         " users=" + usersCount + " qty=" + qtyEach);
    }
}
