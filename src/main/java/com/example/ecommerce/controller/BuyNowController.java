package com.example.ecommerce.controller;

import com.example.ecommerce.model.Product;
import com.example.ecommerce.model.ShoppingCart;
import com.example.ecommerce.model.User;
import com.example.ecommerce.service.ProductService;
import com.example.ecommerce.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/**
 * Controller handling immediate "Buy Now" purchases, direct checkout redirection,
 * pre-login purchase intent preservation, and isolated checkout session management.
 */
@Controller
@RequestMapping("/buy-now")
public class BuyNowController {

    public static final String SESSION_BUY_NOW_CART = "BUY_NOW_CART";
    public static final String SESSION_BUY_NOW_ACTIVE = "BUY_NOW_ACTIVE";
    public static final String SESSION_PENDING_PRODUCT_ID = "PENDING_BUY_NOW_PRODUCT_ID";
    public static final String SESSION_PENDING_QTY = "PENDING_BUY_NOW_QUANTITY";
    public static final String SESSION_PENDING_SIZE = "PENDING_BUY_NOW_SIZE";
    public static final String SESSION_PENDING_COLOR = "PENDING_BUY_NOW_COLOR";

    private final ProductService productService;
    private final UserService userService;

    public BuyNowController(ProductService productService, UserService userService) {
        this.productService = productService;
        this.userService = userService;
    }

    /**
     * Entry point for Buy Now action from Product Detail page or Catalog card.
     */
    @PostMapping
    public String processBuyNow(@RequestParam Long productId,
                                @RequestParam(defaultValue = "1") int quantity,
                                @RequestParam(required = false) String size,
                                @RequestParam(required = false) String color,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {

        if (productId == null || quantity <= 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid product or quantity.");
            return "redirect:/";
        }

        // Validate product exists in catalog
        Optional<Product> productOpt = productService.getProductById(productId);
        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Product not found.");
            return "redirect:/";
        }

        Product product = productOpt.get();

        // Check real-time stock availability
        if (!product.isInStock() || product.getStockQuantity() <= 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "Sorry, \"" + product.getName() + "\" is currently out of stock.");
            return "redirect:/products/" + productId;
        }

        if (product.getStockQuantity() < quantity) {
            redirectAttributes.addFlashAttribute("errorMessage", "Only " + product.getStockQuantity() + " unit(s) of \"" + product.getName() + "\" are available.");
            return "redirect:/products/" + productId;
        }

        // Check user authentication
        Optional<User> currentUserOpt = userService.getCurrentUser();
        if (currentUserOpt.isEmpty()) {
            // User is not logged in: preserve purchase intent in HTTP session
            session.setAttribute(SESSION_PENDING_PRODUCT_ID, productId);
            session.setAttribute(SESSION_PENDING_QTY, quantity);
            if (size != null && !size.isBlank()) session.setAttribute(SESSION_PENDING_SIZE, size);
            if (color != null && !color.isBlank()) session.setAttribute(SESSION_PENDING_COLOR, color);

            redirectAttributes.addFlashAttribute("infoMessage", "Please sign in to proceed with your Buy Now order. Your item is reserved!");
            return "redirect:/login?buyNow=true";
        }

        // User is logged in: construct isolated Buy Now checkout session
        setupBuyNowSession(session, product, quantity);
        return "redirect:/checkout?source=buy-now";
    }

    /**
     * GET fallback to allow convenient direct Buy Now link/redirects.
     */
    @GetMapping
    public String getBuyNow(@RequestParam Long productId,
                            @RequestParam(defaultValue = "1") int quantity,
                            @RequestParam(required = false) String size,
                            @RequestParam(required = false) String color,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {
        return processBuyNow(productId, quantity, size, color, session, redirectAttributes);
    }

    /**
     * Resumes pending Buy Now purchase immediately after successful login.
     */
    @GetMapping("/resume")
    public String resumePendingBuyNow(HttpSession session, RedirectAttributes redirectAttributes) {
        Long productId = (Long) session.getAttribute(SESSION_PENDING_PRODUCT_ID);
        Integer quantity = (Integer) session.getAttribute(SESSION_PENDING_QTY);

        if (productId == null) {
            return "redirect:/checkout";
        }

        int qty = (quantity != null && quantity > 0) ? quantity : 1;

        // Clear pending intent attributes
        session.removeAttribute(SESSION_PENDING_PRODUCT_ID);
        session.removeAttribute(SESSION_PENDING_QTY);
        session.removeAttribute(SESSION_PENDING_SIZE);
        session.removeAttribute(SESSION_PENDING_COLOR);

        Optional<Product> productOpt = productService.getProductById(productId);
        if (productOpt.isEmpty() || !productOpt.get().isInStock() || productOpt.get().getStockQuantity() < qty) {
            redirectAttributes.addFlashAttribute("errorMessage", "The reserved product is no longer available in the requested quantity.");
            return "redirect:/";
        }

        setupBuyNowSession(session, productOpt.get(), qty);
        return "redirect:/checkout?source=buy-now";
    }

    private void setupBuyNowSession(HttpSession session, Product product, int quantity) {
        ShoppingCart buyNowCart = new ShoppingCart();
        buyNowCart.addItem(product, quantity);
        session.setAttribute(SESSION_BUY_NOW_CART, buyNowCart);
        session.setAttribute(SESSION_BUY_NOW_ACTIVE, true);
    }
}
