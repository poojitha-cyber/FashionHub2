package com.example.ecommerce.controller;

import com.example.ecommerce.model.CartItem;
import com.example.ecommerce.model.Product;
import com.example.ecommerce.model.ShoppingCart;
import com.example.ecommerce.model.User;
import com.example.ecommerce.service.CartService;
import com.example.ecommerce.service.CouponService;
import com.example.ecommerce.service.ProductService;
import com.example.ecommerce.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Controller handling shopping cart interactions, quantity adjustments,
 * coupon application, and REST endpoints for interactive JavaScript frontend updates.
 */
@Controller
public class CartController {

    private final CartService cartService;
    private final ProductService productService;
    private final UserService userService;
    private final CouponService couponService;

    public CartController(CartService cartService,
                          ProductService productService,
                          UserService userService,
                          CouponService couponService) {
        this.cartService = cartService;
        this.productService = productService;
        this.userService = userService;
        this.couponService = couponService;
    }

    private User getOptionalCurrentUser() {
        return userService.getCurrentUser().orElse(null);
    }

    /**
     * Display the shopping cart page.
     */
    @GetMapping("/cart")
    public String viewCart(HttpSession session, Model model) {
        ShoppingCart cart = cartService.getCart(session);
        model.addAttribute("cart", cart);
        model.addAttribute("cartItemCount", cart.getTotalQuantity());
        model.addAttribute("activeCoupons", couponService.getActiveCoupons());
        return "cart";
    }

    /**
     * Standard Form POST: Add item to cart and redirect.
     */
    @PostMapping("/cart/add")
    public String addToCart(@RequestParam Long productId,
                            @RequestParam(defaultValue = "1") int quantity,
                            @RequestParam(required = false) String returnUrl,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {

        User user = getOptionalCurrentUser();
        boolean added = cartService.addToCart(session, productId, quantity, user);
        if (added) {
            Optional<Product> productOpt = productService.getProductById(productId);
            String name = productOpt.map(Product::getName).orElse("Product");
            redirectAttributes.addFlashAttribute("successMessage", "Added \"" + name + "\" to your shopping cart!");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Could not add item to cart.");
        }

        if (returnUrl != null && !returnUrl.isBlank()) {
            return "redirect:" + returnUrl;
        }
        return "redirect:/cart";
    }

    /**
     * Standard Form POST: Update item quantity in cart.
     */
    @PostMapping("/cart/update")
    public String updateQuantity(@RequestParam Long productId,
                                 @RequestParam int quantity,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {

        User user = getOptionalCurrentUser();
        cartService.updateQuantity(session, productId, quantity, user);
        redirectAttributes.addFlashAttribute("successMessage", "Cart updated successfully.");
        return "redirect:/cart";
    }

    /**
     * Standard GET/POST: Remove item from cart.
     */
    @RequestMapping(value = "/cart/remove/{productId}", method = {RequestMethod.GET, RequestMethod.POST})
    public String removeItem(@PathVariable Long productId,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {

        User user = getOptionalCurrentUser();
        cartService.removeFromCart(session, productId, user);
        redirectAttributes.addFlashAttribute("successMessage", "Item removed from cart.");
        return "redirect:/cart";
    }

    /**
     * Clear all items in the shopping cart.
     */
    @PostMapping("/cart/clear")
    public String clearCart(HttpSession session, RedirectAttributes redirectAttributes) {
        User user = getOptionalCurrentUser();
        cartService.clearCart(session, user);
        redirectAttributes.addFlashAttribute("successMessage", "Cart has been cleared.");
        return "redirect:/cart";
    }

    /**
     * Apply coupon from cart page.
     */
    @PostMapping("/cart/coupon/apply")
    public String applyCouponInCart(@RequestParam String couponCode,
                                    HttpSession session,
                                    RedirectAttributes redirectAttributes) {
        boolean applied = cartService.applyCoupon(session, couponCode);
        if (applied) {
            redirectAttributes.addFlashAttribute("successMessage", "Coupon \"" + couponCode.toUpperCase() + "\" applied!");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid coupon or order minimum not met.");
        }
        return "redirect:/cart";
    }

    /**
     * Remove coupon from cart page.
     */
    @PostMapping("/cart/coupon/remove")
    public String removeCouponInCart(HttpSession session, RedirectAttributes redirectAttributes) {
        cartService.removeCoupon(session);
        redirectAttributes.addFlashAttribute("infoMessage", "Coupon removed.");
        return "redirect:/cart";
    }

    /**
     * Redirect to the real Checkout flow.
     */
    @GetMapping("/cart/checkout")
    public String proceedToCheckout(HttpSession session) {
        ShoppingCart cart = cartService.getCart(session);
        if (cart.isEmpty()) {
            return "redirect:/cart";
        }
        return "redirect:/checkout";
    }

    // -------------------------------------------------------------
    // REST API Endpoints for Dynamic JavaScript (AJAX) interactions
    // -------------------------------------------------------------

    /**
     * AJAX endpoint to add item without page reload.
     */
    @PostMapping("/api/cart/add")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> apiAddToCart(@RequestParam Long productId,
                                                            @RequestParam(defaultValue = "1") int quantity,
                                                            HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        User user = getOptionalCurrentUser();
        boolean success = cartService.addToCart(session, productId, quantity, user);

        if (success) {
            Optional<Product> productOpt = productService.getProductById(productId);
            ShoppingCart cart = cartService.getCart(session);
            response.put("success", true);
            response.put("message", "Added to cart!");
            response.put("productName", productOpt.map(Product::getName).orElse("Product"));
            response.put("cartCount", cart.getTotalQuantity());
            response.put("cartSubtotal", cart.getFormattedSubtotal());
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "Product not found or invalid quantity.");
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * AJAX endpoint to update quantity and get updated pricing breakdown.
     */
    @PostMapping("/api/cart/update")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> apiUpdateQuantity(@RequestParam Long productId,
                                                                 @RequestParam int quantity,
                                                                 HttpSession session) {
        User user = getOptionalCurrentUser();
        cartService.updateQuantity(session, productId, quantity, user);
        ShoppingCart cart = cartService.getCart(session);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("cartCount", cart.getTotalQuantity());
        response.put("subtotal", cart.getFormattedSubtotal());
        response.put("discount", cart.getFormattedDiscount());
        response.put("shipping", cart.getFormattedShipping());
        response.put("tax", cart.getFormattedTax());
        response.put("total", cart.getFormattedTotal());
        response.put("isEmpty", cart.isEmpty());

        CartItem item = cart.getItemsMap().get(productId);
        if (item != null) {
            response.put("itemSubtotal", item.getFormattedSubtotal());
            response.put("itemQuantity", item.getQuantity());
        } else {
            response.put("itemRemoved", true);
        }

        return ResponseEntity.ok(response);
    }

    /**
     * AJAX endpoint to remove item directly.
     */
    @PostMapping("/api/cart/remove/{productId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> apiRemoveItem(@PathVariable Long productId,
                                                             HttpSession session) {
        User user = getOptionalCurrentUser();
        cartService.removeFromCart(session, productId, user);
        ShoppingCart cart = cartService.getCart(session);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("cartCount", cart.getTotalQuantity());
        response.put("subtotal", cart.getFormattedSubtotal());
        response.put("discount", cart.getFormattedDiscount());
        response.put("shipping", cart.getFormattedShipping());
        response.put("tax", cart.getFormattedTax());
        response.put("total", cart.getFormattedTotal());
        response.put("isEmpty", cart.isEmpty());

        return ResponseEntity.ok(response);
    }
}
