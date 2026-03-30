package com.ecommerce.service;

import java.util.*;

public class DiscountService {
    private final Map<String, Double> percentCoupons = new HashMap<>();
    private final Map<String, Double> flatCoupons = new HashMap<>();

    public DiscountService() {
        percentCoupons.put("SAVE10", 0.10);
        percentCoupons.put("SAVE20", 0.20);
        flatCoupons.put("FLAT200", 200.0);
        flatCoupons.put("FLAT100", 100.0);
    }

    public double calculateDiscount(double subtotal, int totalQuantity, String couponCode) {
        double discount = 0.0;

        // Rule 1: subtotal > 1000 → 10%
        if (subtotal > 1000) {
            discount += subtotal * 0.10;
            System.out.printf("  ✓ Order >$1000 discount: -$%.2f (10%%)%n", subtotal * 0.10);
        }

        // Rule 2: total quantity > 3 → extra 5%
        if (totalQuantity > 3) {
            double extra = subtotal * 0.05;
            discount += extra;
            System.out.printf("  ✓ Bulk qty >3 discount: -$%.2f (5%%)%n", extra);
        }

        // Coupon
        if (couponCode != null && !couponCode.isBlank()) {
            String code = couponCode.trim().toUpperCase();
            if (percentCoupons.containsKey(code)) {
                double couponDiscount = subtotal * percentCoupons.get(code);
                discount += couponDiscount;
                System.out.printf("  ✓ Coupon %s: -$%.2f (%.0f%%)%n",
                        code, couponDiscount, percentCoupons.get(code) * 100);
            } else if (flatCoupons.containsKey(code)) {
                double flat = Math.min(flatCoupons.get(code), subtotal);
                discount += flat;
                System.out.printf("  ✓ Coupon %s: -$%.2f (flat)%n", code, flat);
            } else {
                System.out.println("  ✗ Invalid coupon code: " + couponCode);
            }
        }

        return Math.min(discount, subtotal); // discount can't exceed subtotal
    }

    public void listCoupons() {
        System.out.println("  Available Coupons:");
        percentCoupons.forEach((k, v) -> System.out.printf("    %-10s → %.0f%% off%n", k, v * 100));
        flatCoupons.forEach((k, v) -> System.out.printf("    %-10s → $%.0f flat off%n", k, v));
    }
}
