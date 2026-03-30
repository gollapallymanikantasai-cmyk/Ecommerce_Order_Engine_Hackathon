package services;

import models.Product;

import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

public class ProductService {

    private final ConcurrentHashMap<String, Product> products = new ConcurrentHashMap<>();

    public String addProduct(String productId, String name, double price, int stock) {
        if (productId == null || productId.isBlank())
            return "ERROR: Product ID cannot be empty.";
        if (products.containsKey(productId))
            return "ERROR: Product ID '" + productId + "' already exists.";
        if (stock < 0)
            return "ERROR: Stock cannot be negative.";
        if (price < 0)
            return "ERROR: Price cannot be negative.";

        products.put(productId, new Product(productId, name, price, stock));
        AuditService.log("Product added: " + productId + " | " + name +
                         " | Price:₹" + price + " | Stock:" + stock);
        return "SUCCESS: Product '" + name + "' added with ID: " + productId;
    }

    public String updateStock(String productId, int quantity) {
        Product p = products.get(productId);
        if (p == null) return "ERROR: Product not found.";
        int newStock = p.getStock() + quantity;
        if (newStock < 0) return "ERROR: Stock cannot go negative.";
        p.setStock(newStock);
        AuditService.log("Stock updated: " + productId + " by " + quantity +
                         " | New stock:" + newStock);
        return "SUCCESS: Stock updated. New stock for '" + p.getName() + "': " + newStock;
    }

    public Product getProduct(String productId) {
        return products.get(productId);
    }

    public Collection<Product> getAllProducts() {
        return products.values();
    }

    public boolean exists(String productId) {
        return products.containsKey(productId);
    }
}
