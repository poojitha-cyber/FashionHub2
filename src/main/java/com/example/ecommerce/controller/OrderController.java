package com.example.ecommerce.controller;

import com.example.ecommerce.model.Order;
import com.example.ecommerce.model.User;
import com.example.ecommerce.service.OrderService;
import com.example.ecommerce.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final UserService userService;

    public OrderController(OrderService orderService, UserService userService) {
        this.orderService = orderService;
        this.userService = userService;
    }

    private User getAuthenticatedUser() {
        return userService.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("User not authenticated"));
    }

    @GetMapping
    public String myOrders(Model model) {
        User user = getAuthenticatedUser();
        List<Order> orders = orderService.getUserOrders(user.getId());
        model.addAttribute("orders", orders);
        return "orders/list";
    }

    @GetMapping("/{orderNumber}")
    public String orderDetails(@PathVariable String orderNumber, Model model) {
        User user = getAuthenticatedUser();
        Optional<Order> orderOpt;
        if ("ROLE_ADMIN".equalsIgnoreCase(user.getRole())) {
            orderOpt = orderService.getOrderByNumber(orderNumber);
        } else {
            orderOpt = orderService.getOrderForUser(orderNumber, user.getId());
        }

        if (orderOpt.isEmpty()) {
            return "redirect:/orders?error=not_found";
        }

        model.addAttribute("order", orderOpt.get());
        return "orders/detail";
    }

    @GetMapping("/track/{orderNumber}")
    public String trackOrder(@PathVariable String orderNumber, Model model) {
        User user = getAuthenticatedUser();
        Optional<Order> orderOpt;
        if ("ROLE_ADMIN".equalsIgnoreCase(user.getRole())) {
            orderOpt = orderService.getOrderByNumber(orderNumber);
        } else {
            orderOpt = orderService.getOrderForUser(orderNumber, user.getId());
        }

        if (orderOpt.isEmpty()) {
            return "redirect:/orders?error=not_found";
        }

        Order order = orderOpt.get();
        model.addAttribute("order", order);

        // Timeline stages
        List<String> stages = List.of(
                "ORDER_PLACED",
                "ORDER_CONFIRMED",
                "PROCESSING",
                "PACKED",
                "SHIPPED",
                "OUT_FOR_DELIVERY",
                "DELIVERED"
        );
        int currentStageIndex = stages.indexOf(order.getOrderStatus().toUpperCase());
        if (currentStageIndex < 0 && !"CANCELLED".equalsIgnoreCase(order.getOrderStatus()) && !"RETURNED".equalsIgnoreCase(order.getOrderStatus())) {
            currentStageIndex = 0;
        }

        model.addAttribute("stages", stages);
        model.addAttribute("currentStageIndex", currentStageIndex);
        model.addAttribute("isCancelled", "CANCELLED".equalsIgnoreCase(order.getOrderStatus()));
        model.addAttribute("isReturned", "RETURNED".equalsIgnoreCase(order.getOrderStatus()));

        return "orders/track";
    }

    @PostMapping("/{orderNumber}/cancel")
    public String cancelOrder(@PathVariable String orderNumber,
                              @RequestParam(required = false, defaultValue = "Customer requested cancellation") String reason,
                              @RequestParam(required = false, defaultValue = "detail") String source,
                              RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser();
        boolean cancelled = orderService.cancelOrder(orderNumber, user.getId(), reason);
        if (cancelled) {
            redirectAttributes.addFlashAttribute("successMessage", "Order #" + orderNumber + " has been successfully cancelled. Any online payment has been queued for a full refund.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Order cannot be cancelled at this stage (it may already be in transit or delivered).");
        }

        if ("list".equalsIgnoreCase(source)) {
            return "redirect:/orders";
        } else if ("track".equalsIgnoreCase(source)) {
            return "redirect:/orders/track/" + orderNumber;
        }
        return "redirect:/orders/" + orderNumber;
    }

    @PostMapping("/{orderNumber}/return")
    public String returnOrder(@PathVariable String orderNumber,
                              @RequestParam(required = false, defaultValue = "Defective/Wrong Item") String reason,
                              RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser();
        boolean returned = orderService.returnOrder(orderNumber, user.getId(), reason);
        if (returned) {
            redirectAttributes.addFlashAttribute("successMessage", "Return request registered for order #" + orderNumber + ".");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "This order is not eligible for returns.");
        }
        return "redirect:/orders/" + orderNumber;
    }

    @GetMapping("/{orderNumber}/invoice")
    public String printInvoice(@PathVariable String orderNumber, Model model) {
        User user = getAuthenticatedUser();
        Optional<Order> orderOpt;
        if ("ROLE_ADMIN".equalsIgnoreCase(user.getRole())) {
            orderOpt = orderService.getOrderByNumber(orderNumber);
        } else {
            orderOpt = orderService.getOrderForUser(orderNumber, user.getId());
        }

        if (orderOpt.isEmpty()) {
            return "redirect:/orders";
        }

        model.addAttribute("order", orderOpt.get());
        return "orders/invoice";
    }
}
