package models;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Order {
    private String orderId;
    private String userId;
    private List<CartItem> items;
    private double totalAmount;
    private double discountAmount;
    private double finalAmount;
    private OrderStatus status;
    private LocalDateTime createdAt;
    private boolean returned;

    public Order(String orderId, String userId, List<CartItem> items,
                 double totalAmount, double discountAmount) {
        this.orderId       = orderId;
        this.userId        = userId;
        this.items         = new ArrayList<>(items);
        this.totalAmount   = totalAmount;
        this.discountAmount = discountAmount;
        this.finalAmount   = totalAmount - discountAmount;
        this.status        = OrderStatus.CREATED;
        this.createdAt     = LocalDateTime.now();
        this.returned      = false;
    }

    public boolean transitionTo(OrderStatus next) {
        if (status.canTransitionTo(next)) {
            this.status = next;
            return true;
        }
        return false;
    }

    // Getters
    public String getOrderId()          { return orderId; }
    public String getUserId()           { return userId; }
    public List<CartItem> getItems()    { return items; }
    public double getTotalAmount()      { return totalAmount; }
    public double getDiscountAmount()   { return discountAmount; }
    public double getFinalAmount()      { return finalAmount; }
    public OrderStatus getStatus()      { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public boolean isReturned()         { return returned; }
    public void setReturned(boolean r)  { this.returned = r; }
    public void setFinalAmount(double a){ this.finalAmount = a; }

    @Override
    public String toString() {
        return String.format("Order[%s] User:%s | Total:₹%.2f Discount:₹%.2f Final:₹%.2f | Status:%s | Time:%s",
                orderId, userId, totalAmount, discountAmount, finalAmount, status, createdAt);
    }
}
