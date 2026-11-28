package com.example.ecommerce.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * Coupon entity for promotional discounts.
 */
@Entity
@Table(name = "coupons")
public class Coupon implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    private double discountPercent; // e.g. 20 for 20% off
    private double discountAmount;  // e.g. 50 for fixed $50 off (if percent is 0)
    private double minOrderAmount = 0.0;
    private double maxDiscountAmount = 500.0;
    private boolean active = true;
    private LocalDate expiryDate;

    public Coupon() {
    }

    public Coupon(String code, double discountPercent, double discountAmount, double minOrderAmount,
                  double maxDiscountAmount, boolean active, LocalDate expiryDate) {
        this.code = code != null ? code.trim().toUpperCase() : "";
        this.discountPercent = discountPercent;
        this.discountAmount = discountAmount;
        this.minOrderAmount = minOrderAmount;
        this.maxDiscountAmount = maxDiscountAmount;
        this.active = active;
        this.expiryDate = expiryDate;
    }

    public double calculateDiscount(double subtotal) {
        if (!active || subtotal < minOrderAmount) {
            return 0.0;
        }
        if (expiryDate != null && LocalDate.now().isAfter(expiryDate)) {
            return 0.0;
        }

        double discount = 0.0;
        if (discountPercent > 0) {
            discount = subtotal * (discountPercent / 100.0);
            if (maxDiscountAmount > 0 && discount > maxDiscountAmount) {
                discount = maxDiscountAmount;
            }
        } else if (discountAmount > 0) {
            discount = Math.min(discountAmount, subtotal);
        }
        return Math.round(discount * 100.0) / 100.0;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code != null ? code.trim().toUpperCase() : "";
    }

    public double getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(double discountPercent) {
        this.discountPercent = discountPercent;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(double discountAmount) {
        this.discountAmount = discountAmount;
    }

    public double getMinOrderAmount() {
        return minOrderAmount;
    }

    public void setMinOrderAmount(double minOrderAmount) {
        this.minOrderAmount = minOrderAmount;
    }

    public double getMaxDiscountAmount() {
        return maxDiscountAmount;
    }

    public void setMaxDiscountAmount(double maxDiscountAmount) {
        this.maxDiscountAmount = maxDiscountAmount;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getDescription() {
        if (discountPercent > 0) {
            return ((int) discountPercent) + "% off";
        }
        if (discountAmount > 0) {
            return "$" + String.format("%.2f", discountAmount) + " off";
        }
        return "Special discount";
    }
}
