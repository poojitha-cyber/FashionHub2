package com.example.ecommerce.model;

import java.io.Serializable;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ShoppingCart represents a user's active shopping cart session.
 * Manages cart items, quantities, coupon discounts, and calculates subtotals, tax, shipping, and total.
 */
public class ShoppingCart implements Serializable {
    private static final long serialVersionUID = 1L;

    private static final double TAX_RATE = 0.08; // 8% sales tax
    private static final double FREE_SHIPPING_THRESHOLD = 50.0;
    private static final double STANDARD_SHIPPING_FEE = 5.99;

    private final Map<Long, CartItem> items = new LinkedHashMap<>();

    private String couponCode;
    private double discount = 0.0;

    public ShoppingCart() {
    }

    public void addItem(Product product, int quantity) {
        if (product == null || quantity <= 0) {
            return;
        }

        Long productId = product.getId();
        if (items.containsKey(productId)) {
            CartItem existing = items.get(productId);
            int newQuantity = existing.getQuantity() + quantity;
            // Cap at available stock if stockQuantity > 0
            if (product.getStockQuantity() > 0 && newQuantity > product.getStockQuantity()) {
                newQuantity = product.getStockQuantity();
            }
            existing.setQuantity(newQuantity);
        } else {
            int initialQuantity = quantity;
            if (product.getStockQuantity() > 0 && initialQuantity > product.getStockQuantity()) {
                initialQuantity = product.getStockQuantity();
            }
            items.put(productId, new CartItem(product, initialQuantity));
        }
    }

    public void updateQuantity(Long productId, int quantity) {
        if (productId == null) {
            return;
        }

        if (quantity <= 0) {
            removeItem(productId);
        } else if (items.containsKey(productId)) {
            CartItem item = items.get(productId);
            int validQuantity = quantity;
            if (item.getProduct() != null && item.getProduct().getStockQuantity() > 0) {
                validQuantity = Math.min(validQuantity, item.getProduct().getStockQuantity());
            }
            item.setQuantity(validQuantity);
        }
    }

    public void removeItem(Long productId) {
        if (productId != null) {
            items.remove(productId);
        }
        if (items.isEmpty()) {
            clearCoupon();
        }
    }

    public void clear() {
        items.clear();
        clearCoupon();
    }

    public void applyCoupon(String code, double discountAmount) {
        this.couponCode = code != null ? code.trim().toUpperCase() : null;
        this.discount = Math.max(0.0, discountAmount);
    }

    public void clearCoupon() {
        this.couponCode = null;
        this.discount = 0.0;
    }

    public boolean isCouponApplied() {
        return couponCode != null && !couponCode.isBlank() && discount > 0;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public double getDiscount() {
        return Math.min(discount, getSubtotal());
    }

    public Collection<CartItem> getItems() {
        return items.values();
    }

    public Map<Long, CartItem> getItemsMap() {
        return items;
    }

    public int getTotalQuantity() {
        return items.values().stream()
                .mapToInt(CartItem::getQuantity)
                .sum();
    }

    public double getSubtotal() {
        return items.values().stream()
                .mapToDouble(CartItem::getSubtotal)
                .sum();
    }

    public double getTaxableAmount() {
        return Math.max(0.0, getSubtotal() - getDiscount());
    }

    public double getShipping() {
        if (items.isEmpty()) {
            return 0.0;
        }
        return getTaxableAmount() >= FREE_SHIPPING_THRESHOLD ? 0.0 : STANDARD_SHIPPING_FEE;
    }

    public double getTax() {
        return Math.round(getTaxableAmount() * TAX_RATE * 100.0) / 100.0;
    }

    public double getTotal() {
        if (items.isEmpty()) {
            return 0.0;
        }
        double total = getTaxableAmount() + getTax() + getShipping();
        return Math.round(total * 100.0) / 100.0;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public boolean isFreeShippingEligible() {
        return getTaxableAmount() >= FREE_SHIPPING_THRESHOLD;
    }

    public double getAmountForFreeShipping() {
        double subtotal = getTaxableAmount();
        return subtotal >= FREE_SHIPPING_THRESHOLD ? 0.0 : Math.round((FREE_SHIPPING_THRESHOLD - subtotal) * 100.0) / 100.0;
    }

    // Formatted presentation getters
    public String getFormattedSubtotal() {
        return String.format("$%.2f", getSubtotal());
    }

    public String getFormattedDiscount() {
        return String.format("-$%.2f", getDiscount());
    }

    public String getFormattedShipping() {
        double shipping = getShipping();
        return shipping == 0.0 ? "FREE" : String.format("$%.2f", shipping);
    }

    public String getFormattedTax() {
        return String.format("$%.2f", getTax());
    }

    public String getFormattedTotal() {
        return String.format("$%.2f", getTotal());
    }
}
