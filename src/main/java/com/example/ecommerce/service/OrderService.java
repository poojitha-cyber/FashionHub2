package com.example.ecommerce.service;

import com.example.ecommerce.model.*;
import com.example.ecommerce.repository.OrderItemRepository;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.PaymentRepository;
import com.example.ecommerce.repository.ShipmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final ShipmentRepository shipmentRepository;
    private final ProductService productService;
    private final CouponService couponService;
    private final NotificationService notificationService;

    public OrderService(OrderRepository orderRepository,
                        OrderItemRepository orderItemRepository,
                        PaymentRepository paymentRepository,
                        ShipmentRepository shipmentRepository,
                        ProductService productService,
                        CouponService couponService,
                        NotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentRepository = paymentRepository;
        this.shipmentRepository = shipmentRepository;
        this.productService = productService;
        this.couponService = couponService;
        this.notificationService = notificationService;
    }

    public List<Order> getUserOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public Optional<Order> getOrderById(Long id) {
        return orderRepository.findById(id);
    }

    public Optional<Order> getOrderByNumber(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber);
    }

    public Optional<Order> getOrderForUser(String orderNumber, Long userId) {
        return orderRepository.findByOrderNumberAndUserId(orderNumber, userId);
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public Order createOrder(User user, UserAddress address, ShoppingCart cart, String paymentMethod, String couponCode, String transactionId) {
        if (cart == null || cart.isEmpty()) {
            throw new IllegalArgumentException("Cart is empty");
        }

        Order order = new Order();
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randSuffix = String.format("%04d", new Random().nextInt(10000));
        String orderNumber = "ORD-" + dateStr + "-" + randSuffix;
        order.setOrderNumber(orderNumber);
        order.setUser(user);

        // Snapshot address details
        order.setShippingFullName(address.getFullName());
        order.setShippingMobile(address.getMobileNumber());
        order.setShippingAddress(address.getHouseNo() + ", " + address.getStreetArea() + (address.getLandmark() != null && !address.getLandmark().isBlank() ? ", Near " + address.getLandmark() : ""));
        order.setShippingCity(address.getCity());
        order.setShippingState(address.getState());
        order.setShippingPinCode(address.getPinCode());

        // Snapshot line items
        double subtotal = 0.0;
        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();
            if (product == null) {
                throw new IllegalArgumentException("One of the items in your cart is no longer available.");
            }
            if (product.getStockQuantity() < cartItem.getQuantity()) {
                throw new IllegalArgumentException(
                        "Only " + product.getStockQuantity() + " item(s) of " + product.getName() + " are available."
                );
            }
            OrderItem item = new OrderItem(
                    order,
                    product,
                    product.getName(),
                    product.getImageUrl(),
                    product.getPrice(),
                    cartItem.getQuantity(),
                    cartItem.getSubtotal()
            );
            orderItems.add(item);
            subtotal += cartItem.getSubtotal();

            // Deduct stock quantity
            productService.updateStock(product.getId(), -cartItem.getQuantity());
        }
        order.setItems(orderItems);
        order.setSubtotal(subtotal);

        // Calculate discount
        double discount = 0.0;
        if (couponCode != null && !couponCode.isBlank()) {
            Optional<Coupon> couponOpt = couponService.validateCoupon(couponCode, subtotal);
            if (couponOpt.isPresent()) {
                discount = couponOpt.get().calculateDiscount(subtotal);
                order.setCouponCode(couponOpt.get().getCode());
            }
        }
        order.setDiscount(discount);

        double taxableAmount = Math.max(0, subtotal - discount);
        double tax = Math.round(taxableAmount * 0.08 * 100.0) / 100.0;
        order.setTax(tax);

        // Free shipping for orders over $50
        double shippingFee = taxableAmount >= 50.0 ? 0.0 : 5.99;
        order.setShippingFee(shippingFee);

        double total = taxableAmount + tax + shippingFee;
        order.setTotal(Math.round(total * 100.0) / 100.0);

        order.setPaymentMethod(paymentMethod != null ? paymentMethod.toUpperCase() : "COD");
        if ("RAZORPAY".equalsIgnoreCase(paymentMethod)) {
            order.setPaymentStatus("PAID");
            order.setOrderStatus("ORDER_CONFIRMED");
        } else {
            order.setPaymentStatus("PENDING");
            order.setOrderStatus("ORDER_PLACED");
        }

        order.setCreatedAt(LocalDateTime.now());
        order.setEstimatedDeliveryDate(LocalDate.now().plusDays(4));

        String trackingNumber = "FH-EXP-" + System.currentTimeMillis() % 100000000;
        order.setTrackingNumber(trackingNumber);

        Order savedOrder = orderRepository.save(order);

        // Create Shipment record
        Shipment shipment = new Shipment(savedOrder, trackingNumber, "FashionHub Express", savedOrder.getEstimatedDeliveryDate());
        shipment.setStatus(savedOrder.getOrderStatus());
        shipmentRepository.save(shipment);
        savedOrder.setShipment(shipment);

        // Create Payment record
        String txId = transactionId != null && !transactionId.isBlank() ? transactionId : ("TXN-" + System.currentTimeMillis() % 10000000);
        Payment payment = new Payment(savedOrder, savedOrder.getPaymentMethod(), txId, savedOrder.getTotal(), savedOrder.getPaymentStatus());
        paymentRepository.save(payment);
        savedOrder.setPayment(payment);

        // Emit In-App Notifications
        notificationService.notifyUser(
                user,
                "Order Placed Successfully! 🛍️",
                "Your order #" + savedOrder.getOrderNumber() + " for " + savedOrder.getFormattedTotal() + " has been placed successfully. You can track your shipment anytime.",
                "ORDER",
                "/orders/track/" + savedOrder.getOrderNumber()
        );

        if ("PAID".equalsIgnoreCase(savedOrder.getPaymentStatus())) {
            notificationService.notifyUser(
                    user,
                    "Payment Confirmed ✅",
                    "Payment of " + savedOrder.getFormattedTotal() + " via " + savedOrder.getPaymentMethod() + " was successfully verified. Transaction ID: " + txId,
                    "PAYMENT",
                    "/orders/" + savedOrder.getOrderNumber()
            );
        }

        return savedOrder;
    }

    @Transactional
    public void updateOrderStatus(Long orderId, String newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));

        String oldStatus = order.getOrderStatus();
        order.setOrderStatus(newStatus);

        if (order.getShipment() != null) {
            order.getShipment().setStatus(newStatus);
            if ("SHIPPED".equalsIgnoreCase(newStatus) && order.getShipment().getShippedDate() == null) {
                order.getShipment().setShippedDate(LocalDateTime.now());
            } else if ("DELIVERED".equalsIgnoreCase(newStatus)) {
                order.getShipment().setDeliveredDate(LocalDateTime.now());
                order.setPaymentStatus("PAID"); // In COD, delivered implies payment collected
            }
            shipmentRepository.save(order.getShipment());
        }

        orderRepository.save(order);

        // Dispatch status-specific notifications to customer
        User customer = order.getUser();
        switch (newStatus.toUpperCase()) {
            case "ORDER_CONFIRMED" -> notificationService.notifyUser(
                    customer,
                    "Order Confirmed 👍",
                    "Great news! Your order #" + order.getOrderNumber() + " has been confirmed and is being prepared.",
                    "ORDER",
                    "/orders/track/" + order.getOrderNumber()
            );
            case "PACKED" -> notificationService.notifyUser(
                    customer,
                    "Order Packed 📦",
                    "Your order #" + order.getOrderNumber() + " has been packed and handed over to our courier partner.",
                    "ORDER",
                    "/orders/track/" + order.getOrderNumber()
            );
            case "SHIPPED" -> notificationService.notifyUser(
                    customer,
                    "Order Shipped 🚚",
                    "Your order #" + order.getOrderNumber() + " is on the way with FashionHub Express! Tracking ID: " + order.getTrackingNumber(),
                    "ORDER",
                    "/orders/track/" + order.getOrderNumber()
            );
            case "OUT_FOR_DELIVERY" -> notificationService.notifyUser(
                    customer,
                    "Out for Delivery 🛵",
                    "Your FashionHub package #" + order.getOrderNumber() + " is out for delivery today. Please keep your phone available.",
                    "ORDER",
                    "/orders/track/" + order.getOrderNumber()
            );
            case "DELIVERED" -> notificationService.notifyUser(
                    customer,
                    "Delivered! 🎁",
                    "Your package for order #" + order.getOrderNumber() + " has been delivered. We hope you love your new fashion picks!",
                    "ORDER",
                    "/orders/" + order.getOrderNumber()
            );
            case "CANCELLED" -> {
                // Restore inventory stock to catalog
                for (OrderItem item : order.getItems()) {
                    if (item.getProduct() != null) {
                        productService.updateStock(item.getProduct().getId(), item.getQuantity());
                    }
                }

                // If payment was completed, trigger refund workflow
                if ("PAID".equalsIgnoreCase(order.getPaymentStatus())) {
                    order.setPaymentStatus("REFUND_INITIATED");
                    if (order.getPayment() != null) {
                        order.getPayment().setStatus("REFUND_INITIATED");
                        paymentRepository.save(order.getPayment());
                    }
                }

                String refundNote = "REFUND_INITIATED".equalsIgnoreCase(order.getPaymentStatus()) ?
                        " A full refund of " + order.getFormattedTotal() + " has been initiated to your original payment method (3-5 business days)." :
                        " No charges were incurred.";

                notificationService.notifyUser(
                        customer,
                        "Order Cancelled ❌",
                        "Your order #" + order.getOrderNumber() + " was cancelled." + refundNote,
                        "ORDER",
                        "/orders"
                );
            }
            case "RETURNED" -> notificationService.notifyUser(
                    customer,
                    "Return Request Initiated 🔄",
                    "Return request registered for order #" + order.getOrderNumber() + ". A pickup agent will visit your address shortly.",
                    "ORDER",
                    "/orders/" + order.getOrderNumber()
            );
        }
    }

    @Transactional
    public boolean cancelOrder(String orderNumber, Long userId) {
        return cancelOrder(orderNumber, userId, "Customer requested cancellation");
    }

    @Transactional
    public boolean cancelOrder(String orderNumber, Long userId, String reason) {
        Optional<Order> orderOpt = orderRepository.findByOrderNumberAndUserId(orderNumber, userId);
        if (orderOpt.isPresent()) {
            Order order = orderOpt.get();
            if (order.canBeCancelled()) {
                if (order.getShipment() != null && reason != null && !reason.isBlank()) {
                    order.getShipment().setDeliveryNotes("Cancellation reason: " + reason);
                }
                updateOrderStatus(order.getId(), "CANCELLED");
                return true;
            }
        }
        return false;
    }

    @Transactional
    public boolean returnOrder(String orderNumber, Long userId, String reason) {
        Optional<Order> orderOpt = orderRepository.findByOrderNumberAndUserId(orderNumber, userId);
        if (orderOpt.isPresent()) {
            Order order = orderOpt.get();
            if (order.canBeReturned()) {
                updateOrderStatus(order.getId(), "RETURNED");
                return true;
            }
        }
        return false;
    }

    public double calculateTotalRevenue() {
        return orderRepository.calculateTotalRevenue();
    }

    public long getTotalOrdersCount() {
        return orderRepository.count();
    }

    public Map<String, Long> getOrderStatusStatistics() {
        Map<String, Long> stats = new LinkedHashMap<>();
        for (String status : List.of("ORDER_PLACED", "ORDER_CONFIRMED", "PROCESSING", "PACKED", "SHIPPED", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED", "RETURNED")) {
            stats.put(status, orderRepository.countByOrderStatus(status));
        }
        return stats;
    }
}
