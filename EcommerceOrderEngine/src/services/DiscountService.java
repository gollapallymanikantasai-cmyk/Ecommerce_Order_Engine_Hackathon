package services;

import models.CartItem;

import java.util.List;

public class DiscountService {

    public static final String COUPON_SAVE10  = "SAVE10";
    public static final String COUPON_FLAT200 = "FLAT200";

    /**
     * Calculates total discount.
     * Rules:
     *   - Total > 1000 → 10% off
     *   - Any single product qty > 3 → extra 5%
     *   - Coupon SAVE10 → 10% off total
     *   - Coupon FLAT200 → ₹200 off
     */
    public double calculateDiscount(List<CartItem> items, double total, String couponCode) {
        double discount = 0;

        // Rule 1: total > 1000 → 10%
        if (total > 1000) discount += total * 0.10;

        // Rule 2: any product qty > 3 → extra 5%
        boolean bulkApplied = false;
        for (CartItem item : items) {
            if (item.getQuantity() > 3 && !bulkApplied) {
                discount += total * 0.05;
                bulkApplied = true;
                break;
            }
        }

        // Rule 3: coupon
        if (couponCode != null) {
            switch (couponCode.toUpperCase()) {
                case COUPON_SAVE10:
                    discount += total * 0.10;
                    break;
                case COUPON_FLAT200:
                    discount += 200;
                    break;
                default:
                    System.out.println("  [Discount] Invalid coupon code ignored.");
            }
        }

        // Discount cannot exceed total
        return Math.min(discount, total);
    }

    public boolean isValidCoupon(String code) {
        return COUPON_SAVE10.equalsIgnoreCase(code) || COUPON_FLAT200.equalsIgnoreCase(code);
    }
}
