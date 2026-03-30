package models;

public class Product {
    private String productId;
    private String name;
    private double price;
    private int stock;
    private int reservedStock;

    public Product(String productId, String name, double price, int stock) {
        this.productId = productId;
        this.name = name;
        this.price = price;
        this.stock = stock;
        this.reservedStock = 0;
    }

    public synchronized boolean reserveStock(int quantity) {
        int available = stock - reservedStock;
        if (quantity > available) return false;
        reservedStock += quantity;
        return true;
    }

    public synchronized void releaseReservation(int quantity) {
        reservedStock = Math.max(0, reservedStock - quantity);
    }

    public synchronized void confirmSale(int quantity) {
        stock -= quantity;
        reservedStock = Math.max(0, reservedStock - quantity);
    }

    public synchronized void restoreStock(int quantity) {
        stock += quantity;
    }

    public synchronized int getAvailableStock() {
        return stock - reservedStock;
    }

    public synchronized boolean isLowStock() {
        return stock <= 5;
    }

    // Getters & Setters
    public String getProductId()       { return productId; }
    public String getName()            { return name; }
    public double getPrice()           { return price; }
    public int getStock()              { return stock; }
    public int getReservedStock()      { return reservedStock; }
    public void setStock(int stock)    { this.stock = stock; }
    public void setPrice(double price) { this.price = price; }

    @Override
    public String toString() {
        return String.format("[%s] %s | Price: ₹%.2f | Stock: %d | Reserved: %d | Available: %d",
                productId, name, price, stock, reservedStock, getAvailableStock());
    }
}
