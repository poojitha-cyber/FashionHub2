package com.example.ecommerce.controller;

import com.example.ecommerce.model.User;
import com.example.ecommerce.model.WishlistItem;
import com.example.ecommerce.service.CartService;
import com.example.ecommerce.service.UserService;
import com.example.ecommerce.service.WishlistService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;
    private final UserService userService;
    private final CartService cartService;

    public WishlistController(WishlistService wishlistService,
                              UserService userService,
                              CartService cartService) {
        this.wishlistService = wishlistService;
        this.userService = userService;
        this.cartService = cartService;
    }

    private User getAuthenticatedUser() {
        return userService.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("User not authenticated"));
    }

    @GetMapping
    public String viewWishlist(Model model) {
        User user = getAuthenticatedUser();
        List<WishlistItem> items = wishlistService.getUserWishlistItems(user.getId());
        model.addAttribute("wishlistItems", items);
        return "wishlist/index";
    }

    @PostMapping("/add/{productId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> addToWishlistAjax(@PathVariable Long productId) {
        Map<String, Object> response = new HashMap<>();
        Optional<User> userOpt = userService.getCurrentUser();
        if (userOpt.isEmpty()) {
            response.put("success", false);
            response.put("requiresLogin", true);
            response.put("message", "Please log in to add items to your wishlist.");
            return ResponseEntity.status(401).body(response);
        }

        User user = userOpt.get();
        boolean added = wishlistService.addToWishlist(user, productId);
        response.put("success", true);
        response.put("added", added);
        response.put("wishlistCount", wishlistService.getWishlistCount(user.getId()));
        response.put("message", added ? "Added to your wishlist! ❤️" : "Item is already in your wishlist.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/remove/{productId}")
    public String removeFromWishlist(@PathVariable Long productId,
                                     @RequestParam(required = false) String returnUrl,
                                     RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser();
        wishlistService.removeFromWishlist(user, productId);
        redirectAttributes.addFlashAttribute("successMessage", "Item removed from wishlist.");

        if (returnUrl != null && !returnUrl.isBlank()) {
            return "redirect:" + returnUrl;
        }
        return "redirect:/wishlist";
    }

    @PostMapping("/move-to-cart/{productId}")
    public String moveToCart(@PathVariable Long productId,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser();
        cartService.addToCart(session, productId, 1, user);
        wishlistService.removeFromWishlist(user, productId);
        redirectAttributes.addFlashAttribute("successMessage", "Moved item to shopping cart!");
        return "redirect:/cart";
    }
}
