package services;

import models.CartItem;
import models.Product;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class CartService {

    // userId -> list of cart items
    private final ConcurrentHashMap<String, List<CartItem>> carts = new ConcurrentHashMap<>();

    private final ProductService productService;

    public CartService(ProductService productService) {
        this.productService = productService;
    }

    public String addToCart(String userId, String productId, int quantity) {
        Product product = productService.getProduct(productId);
        if (product == null)   return "ERROR: Product not found.";
        if (quantity <= 0)     return "ERROR: Quantity must be positive.";

        // Reserve stock (prevents overselling)
        synchronized (product) {
            if (!product.reserveStock(quantity))
                return "ERROR: Insufficient stock. Available: " + product.getAvailableStock();
        }

        List<CartItem> cart = carts.computeIfAbsent(userId, k -> new ArrayList<>());
        synchronized (cart) {
            // Check if product already in cart — just increase qty
            for (CartItem item : cart) {
                if (item.getProduct().getProductId().equals(productId)) {
                    item.setQuantity(item.getQuantity() + quantity);
                    AuditService.log(userId + " updated cart: " + productId + " qty=" + item.getQuantity());
                    return "SUCCESS: Updated quantity for '" + product.getName() + "' in cart.";
                }
            }
            cart.add(new CartItem(product, quantity));
        }
        AuditService.log(userId + " added to cart: " + productId + " qty=" + quantity);
        return "SUCCESS: Added '" + product.getName() + "' x" + quantity + " to cart.";
    }

    public String removeFromCart(String userId, String productId) {
        List<CartItem> cart = carts.get(userId);
        if (cart == null || cart.isEmpty()) return "ERROR: Cart is empty.";

        synchronized (cart) {
            CartItem toRemove = null;
            for (CartItem item : cart) {
                if (item.getProduct().getProductId().equals(productId)) {
                    toRemove = item;
                    break;
                }
            }
            if (toRemove == null) return "ERROR: Product not found in cart.";
            toRemove.getProduct().releaseReservation(toRemove.getQuantity());
            cart.remove(toRemove);
        }
        AuditService.log(userId + " removed from cart: " + productId);
        return "SUCCESS: Removed product from cart.";
    }

    public String updateQuantity(String userId, String productId, int newQty) {
        if (newQty <= 0) return removeFromCart(userId, productId);
        List<CartItem> cart = carts.get(userId);
        if (cart == null) return "ERROR: Cart not found.";

        synchronized (cart) {
            for (CartItem item : cart) {
                if (item.getProduct().getProductId().equals(productId)) {
                    int diff = newQty - item.getQuantity();
                    Product p = item.getProduct();
                    if (diff > 0) {
                        synchronized (p) {
                            if (!p.reserveStock(diff))
                                return "ERROR: Not enough stock. Available: " + p.getAvailableStock();
                        }
                    } else {
                        p.releaseReservation(-diff);
                    }
                    item.setQuantity(newQty);
                    return "SUCCESS: Quantity updated to " + newQty;
                }
            }
        }
        return "ERROR: Product not in cart.";
    }

    public List<CartItem> getCart(String userId) {
        return carts.getOrDefault(userId, new ArrayList<>());
    }

    public void clearCart(String userId) {
        List<CartItem> cart = carts.get(userId);
        if (cart != null) {
            synchronized (cart) {
                for (CartItem item : cart)
                    item.getProduct().releaseReservation(item.getQuantity());
                cart.clear();
            }
        }
    }

    /** Clear cart WITHOUT releasing stock (after order confirmed) */
    public void clearCartAfterOrder(String userId) {
        List<CartItem> cart = carts.get(userId);
        if (cart != null) {
            synchronized (cart) {
                cart.clear();
            }
        }
    }

    public double getCartTotal(String userId) {
        return getCart(userId).stream().mapToDouble(CartItem::getSubtotal).sum();
    }
}
