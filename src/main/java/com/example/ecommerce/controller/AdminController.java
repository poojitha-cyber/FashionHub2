package com.example.ecommerce.controller;

import com.example.ecommerce.model.Category;
import com.example.ecommerce.model.Coupon;
import com.example.ecommerce.model.Order;
import com.example.ecommerce.model.Product;
import com.example.ecommerce.repository.CategoryRepository;
import com.example.ecommerce.service.CouponService;
import com.example.ecommerce.service.OrderService;
import com.example.ecommerce.service.ProductService;
import com.example.ecommerce.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final OrderService orderService;
    private final ProductService productService;
    private final UserService userService;
    private final CouponService couponService;
    private final CategoryRepository categoryRepository;

    public AdminController(OrderService orderService,
                           ProductService productService,
                           UserService userService,
                           CouponService couponService,
                           CategoryRepository categoryRepository) {
        this.orderService = orderService;
        this.productService = productService;
        this.userService = userService;
        this.couponService = couponService;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    public String adminDashboard(Model model) {
        model.addAttribute("totalRevenue", orderService.calculateTotalRevenue());
        model.addAttribute("totalOrders", orderService.getTotalOrdersCount());
        model.addAttribute("totalUsers", userService.getTotalUsersCount());
        model.addAttribute("totalProducts", productService.getTotalProductsCount());
        model.addAttribute("orderStats", orderService.getOrderStatusStatistics());
        model.addAttribute("recentOrders", orderService.getAllOrders().stream().limit(8).toList());
        return "admin/dashboard";
    }

    // --- Order Management ---

    @GetMapping("/orders")
    public String manageOrders(@RequestParam(required = false) String status, Model model) {
        List<Order> orders = orderService.getAllOrders();
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            orders = orders.stream().filter(o -> status.equalsIgnoreCase(o.getOrderStatus())).toList();
        }
        model.addAttribute("orders", orders);
        model.addAttribute("selectedStatus", status != null ? status : "ALL");
        model.addAttribute("statusOptions", List.of(
                "ORDER_PLACED", "ORDER_CONFIRMED", "PROCESSING",
                "PACKED", "SHIPPED", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED", "RETURNED"
        ));
        return "admin/orders";
    }

    @PostMapping("/orders/{id}/status")
    public String updateOrderStatus(@PathVariable Long id,
                                    @RequestParam String status,
                                    RedirectAttributes redirectAttributes) {
        try {
            orderService.updateOrderStatus(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Order status updated to " + status + ".");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to update order status: " + e.getMessage());
        }
        return "redirect:/admin/orders";
    }

    // --- Product Management ---

    @GetMapping("/products")
    public String manageProducts(Model model) {
        model.addAttribute("products", productService.getAllProducts());
        return "admin/products";
    }

    @GetMapping("/products/add")
    public String addProductPage(Model model) {
        model.addAttribute("product", new Product());
        model.addAttribute("categories", productService.getAllCategories());
        return "admin/product-form";
    }

    @GetMapping("/products/edit/{id}")
    public String editProductPage(@PathVariable Long id, Model model) {
        Product product = productService.getProductById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        model.addAttribute("product", product);
        model.addAttribute("categories", productService.getAllCategories());
        return "admin/product-form";
    }

    @PostMapping("/products/save")
    public String saveProduct(@ModelAttribute Product product,
                              @RequestParam(required = false) String featuresText,
                              RedirectAttributes redirectAttributes) {
        if (featuresText != null && !featuresText.isBlank()) {
            List<String> featureList = Arrays.stream(featuresText.split("\n"))
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .toList();
            product.setFeatures(featureList);
        }

        if (product.getOriginalPrice() <= 0) {
            product.setOriginalPrice(Math.round(product.getPrice() * 1.35 * 100.0) / 100.0);
        }

        productService.saveProduct(product);
        redirectAttributes.addFlashAttribute("successMessage", "Product saved successfully!");
        return "redirect:/admin/products";
    }

    @PostMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            productService.deleteProduct(id);
            redirectAttributes.addFlashAttribute("successMessage", "Product deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cannot delete product: " + e.getMessage());
        }
        return "redirect:/admin/products";
    }

    // --- Category Management ---

    @GetMapping("/categories")
    public String manageCategories(Model model) {
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("newCategory", new Category());
        return "admin/categories";
    }

    @PostMapping("/categories/save")
    public String saveCategory(@ModelAttribute Category category, RedirectAttributes redirectAttributes) {
        if (category.getSlug() == null || category.getSlug().isBlank()) {
            category.setSlug(category.getName().trim().toLowerCase().replaceAll("[^a-z0-9]", "-"));
        }
        categoryRepository.save(category);
        redirectAttributes.addFlashAttribute("successMessage", "Category saved successfully!");
        return "redirect:/admin/categories";
    }

    // --- Coupon Management ---

    @GetMapping("/coupons")
    public String manageCoupons(Model model) {
        model.addAttribute("coupons", couponService.getAllCoupons());
        model.addAttribute("newCoupon", new Coupon("", 15.0, 0.0, 50.0, 100.0, true, LocalDate.now().plusMonths(3)));
        return "admin/coupons";
    }

    @PostMapping("/coupons/save")
    public String saveCoupon(@ModelAttribute Coupon coupon, RedirectAttributes redirectAttributes) {
        couponService.saveCoupon(coupon);
        redirectAttributes.addFlashAttribute("successMessage", "Coupon saved successfully!");
        return "redirect:/admin/coupons";
    }

    @PostMapping("/coupons/toggle/{id}")
    public String toggleCoupon(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        couponService.toggleCouponStatus(id);
        redirectAttributes.addFlashAttribute("successMessage", "Coupon status updated.");
        return "redirect:/admin/coupons";
    }

    @PostMapping("/coupons/delete/{id}")
    public String deleteCoupon(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        couponService.deleteCoupon(id);
        redirectAttributes.addFlashAttribute("successMessage", "Coupon deleted.");
        return "redirect:/admin/coupons";
    }

    // --- Customer List ---

    @GetMapping("/users")
    public String manageUsers(Model model) {
        model.addAttribute("users", userService.getAllUsers());
        return "admin/users";
    }
}
