package com.example.ecommerce.controller;

import com.example.ecommerce.model.User;
import com.example.ecommerce.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Collections;
import java.util.Optional;

@ControllerAdvice
public class GlobalControllerAdvice {

    private final UserService userService;
    private final CartService cartService;
    private final WishlistService wishlistService;
    private final NotificationService notificationService;
    private final ProductService productService;

    public GlobalControllerAdvice(UserService userService,
                                  CartService cartService,
                                  WishlistService wishlistService,
                                  NotificationService notificationService,
                                  ProductService productService) {
        this.userService = userService;
        this.cartService = cartService;
        this.wishlistService = wishlistService;
        this.notificationService = notificationService;
        this.productService = productService;
    }

    @ModelAttribute
    public void addGlobalAttributes(HttpSession session, Model model) {
        Optional<User> currentUserOpt = userService.getCurrentUser();
        if (currentUserOpt.isPresent()) {
            User user = currentUserOpt.get();
            model.addAttribute("currentUser", user);
            model.addAttribute("isAdmin", "ROLE_ADMIN".equalsIgnoreCase(user.getRole()));
            model.addAttribute("unreadNotificationsCount", notificationService.getUnreadCount(user.getId()));
            model.addAttribute("recentNotifications", notificationService.getRecentNotifications(user.getId()));
            model.addAttribute("wishlistCount", wishlistService.getWishlistCount(user.getId()));

            // Ensure DB cart is synced into session upon active navigation
            cartService.loadCartFromDatabase(user, session);
        } else {
            model.addAttribute("currentUser", null);
            model.addAttribute("isAdmin", false);
            model.addAttribute("unreadNotificationsCount", 0L);
            model.addAttribute("recentNotifications", Collections.emptyList());
            model.addAttribute("wishlistCount", 0);
        }

        model.addAttribute("cartItemCount", cartService.getCartItemCount(session));
        model.addAttribute("headerCategories", productService.getAllCategories());
    }
}
