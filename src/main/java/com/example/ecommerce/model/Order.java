package com.example.ecommerce.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Order entity representing customer orders, preserving price snapshots and shipping information.
 */
@Entity
@Table(name = "orders")
public class Order implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Snapshot address fields
    @Column(nullable = false, length = 100)
    private String shippingFullName;

    @Column(nullable = false, length = 20)
    private String shippingMobile;

    @Column(nullable = false, length = 500)
    private String shippingAddress;

    @Column(nullable = false, length = 100)
    private String shippingCity;

    @Column(nullable = false, length = 100)
    private String shippingState;

    @Column(nullable = false, length = 15)
    private String shippingPinCode;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    private double subtotal;
    private double tax;
    private double shippingFee;
    private double discount;
    private String couponCode;
    private double total;

    @Column(nullable = false, length = 30)
    private String paymentMethod; // COD, RAZORPAY

    @Column(nullable = false, length = 30)
    private String paymentStatus = "PENDING"; // PENDING, PAID, FAILED

    @Column(nullable = false, length = 30)
    private String orderStatus = "ORDER_PLACED";
    // ORDER_PLACED, ORDER_CONFIRMED, PROCESSING, PACKED, SHIPPED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED, RETURNED

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDate estimatedDeliveryDate;

    @Column(length = 100)
    private String trackingNumber;

    @OneToOne(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private Shipment shipment;

    @OneToOne(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private Payment payment;

    public Order() {
    }

    public boolean canBeCancelled() {
        return "ORDER_PLACED".equalsIgnoreCase(orderStatus)
                || "ORDER_CONFIRMED".equalsIgnoreCase(orderStatus)
                || "PROCESSING".equalsIgnoreCase(orderStatus)
                || "PACKED".equalsIgnoreCase(orderStatus);
    }

    public boolean isCancelled() {
        return "CANCELLED".equalsIgnoreCase(orderStatus);
    }

    public boolean isRefundInitiated() {
        return "REFUND_INITIATED".equalsIgnoreCase(paymentStatus) || "REFUNDED".equalsIgnoreCase(paymentStatus);
    }

    public boolean canBeReturned() {
        return "DELIVERED".equalsIgnoreCase(orderStatus);
    }

    public String getFormattedStatus() {
        if (orderStatus == null) return "Pending";
        return switch (orderStatus.toUpperCase()) {
            case "ORDER_PLACED" -> "Order Placed";
            case "ORDER_CONFIRMED" -> "Order Confirmed";
            case "PROCESSING" -> "Processing";
            case "PACKED" -> "Packed";
            case "SHIPPED" -> "Shipped";
            case "OUT_FOR_DELIVERY" -> "Out for Delivery";
            case "DELIVERED" -> "Delivered";
            case "CANCELLED" -> "Cancelled";
            case "RETURNED" -> "Returned";
            default -> orderStatus;
        };
    }

    public String getStatusBadgeClass() {
        if (orderStatus == null) return "status-pending";
        return switch (orderStatus.toUpperCase()) {
            case "DELIVERED" -> "status-delivered";
            case "CANCELLED", "RETURNED" -> "status-cancelled";
            case "SHIPPED", "OUT_FOR_DELIVERY" -> "status-shipped";
            default -> "status-processing";
        };
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public void setOrderNumber(String orderNumber) {
        this.orderNumber = orderNumber;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getShippingFullName() {
        return shippingFullName;
    }

    public void setShippingFullName(String shippingFullName) {
        this.shippingFullName = shippingFullName;
    }

    public String getShippingMobile() {
        return shippingMobile;
    }

    public void setShippingMobile(String shippingMobile) {
        this.shippingMobile = shippingMobile;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(String shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public String getShippingCity() {
        return shippingCity;
    }

    public void setShippingCity(String shippingCity) {
        this.shippingCity = shippingCity;
    }

    public String getShippingState() {
        return shippingState;
    }

    public void setShippingState(String shippingState) {
        this.shippingState = shippingState;
    }

    public String getShippingPinCode() {
        return shippingPinCode;
    }

    public void setShippingPinCode(String shippingPinCode) {
        this.shippingPinCode = shippingPinCode;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public void setItems(List<OrderItem> items) {
        this.items = items;
    }

    public double getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(double subtotal) {
        this.subtotal = subtotal;
    }

    public double getTax() {
        return tax;
    }

    public void setTax(double tax) {
        this.tax = tax;
    }

    public double getShippingFee() {
        return shippingFee;
    }

    public void setShippingFee(double shippingFee) {
        this.shippingFee = shippingFee;
    }

    public double getDiscount() {
        return discount;
    }

    public void setDiscount(double discount) {
        this.discount = discount;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getOrderStatus() {
        return orderStatus;
    }

    public void setOrderStatus(String orderStatus) {
        this.orderStatus = orderStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDate getEstimatedDeliveryDate() {
        return estimatedDeliveryDate;
    }

    public void setEstimatedDeliveryDate(LocalDate estimatedDeliveryDate) {
        this.estimatedDeliveryDate = estimatedDeliveryDate;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public void setTrackingNumber(String trackingNumber) {
        this.trackingNumber = trackingNumber;
    }

    public Shipment getShipment() {
        return shipment;
    }

    public void setShipment(Shipment shipment) {
        this.shipment = shipment;
    }

    public Payment getPayment() {
        return payment;
    }

    public void setPayment(Payment payment) {
        this.payment = payment;
    }

    public String getFormattedTotal() {
        return String.format("$%.2f", total);
    }

    public String getFormattedSubtotal() {
        return String.format("$%.2f", subtotal);
    }

    public String getFormattedTax() {
        return String.format("$%.2f", tax);
    }

    public String getFormattedShippingFee() {
        return shippingFee == 0.0 ? "FREE" : String.format("$%.2f", shippingFee);
    }

    public String getFormattedDiscount() {
        return String.format("-$%.2f", discount);
    }
}
