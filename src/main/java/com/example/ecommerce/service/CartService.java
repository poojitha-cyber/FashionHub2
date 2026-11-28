package com.example.ecommerce.service;

import com.example.ecommerce.model.*;
import com.example.ecommerce.repository.CartItemRepository;
import com.example.ecommerce.repository.CartRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Service managing shopping cart operations stored within HTTP session and persisted for logged-in users.
 */
@Service
public class CartService {

    public static final String SESSION_CART_KEY = "SHOPPING_CART";

    private final ProductService productService;
    private final CouponService couponService;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;

    public CartService(ProductService productService,
                       CouponService couponService,
                       CartRepository cartRepository,
                       CartItemRepository cartItemRepository) {
        this.productService = productService;
        this.couponService = couponService;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
    }

    /**
     * Retrieve the current session cart, or initialize a new one if not present.
     */
    public ShoppingCart getCart(HttpSession session) {
        ShoppingCart cart = (ShoppingCart) session.getAttribute(SESSION_CART_KEY);
        if (cart == null) {
            cart = new ShoppingCart();
            session.setAttribute(SESSION_CART_KEY, cart);
        }
        return cart;
    }

    /**
     * Add a product with the specified quantity to the session cart and DB (if logged in).
     */
    public boolean addToCart(HttpSession session, Long productId, int quantity, User user) {
        if (productId == null || quantity <= 0) {
            return false;
        }

        Optional<Product> productOpt = productService.getProductById(productId);
        if (productOpt.isPresent()) {
            ShoppingCart cart = getCart(session);
            cart.addItem(productOpt.get(), quantity);

            if (user != null) {
                syncToDatabase(user, cart);
            }
            return true;
        }
        return false;
    }

    /**
     * Backward-compatible addToCart method without explicit user argument.
     */
    public boolean addToCart(HttpSession session, Long productId, int quantity) {
        return addToCart(session, productId, quantity, null);
    }

    /**
     * Update the quantity of a product in the session cart and DB (if logged in).
     */
    public void updateQuantity(HttpSession session, Long productId, int quantity, User user) {
        ShoppingCart cart = getCart(session);
        cart.updateQuantity(productId, quantity);
        if (user != null) {
            syncToDatabase(user, cart);
        }
    }

    public void updateQuantity(HttpSession session, Long productId, int quantity) {
        updateQuantity(session, productId, quantity, null);
    }

    /**
     * Remove a product completely from the session cart and DB (if logged in).
     */
    public void removeFromCart(HttpSession session, Long productId, User user) {
        ShoppingCart cart = getCart(session);
        cart.removeItem(productId);
        if (user != null) {
            syncToDatabase(user, cart);
        }
    }

    public void removeFromCart(HttpSession session, Long productId) {
        removeFromCart(session, productId, null);
    }

    /**
     * Clear all items in the shopping cart and DB (if logged in).
     */
    public void clearCart(HttpSession session, User user) {
        ShoppingCart cart = getCart(session);
        cart.clear();
        if (user != null) {
            cartRepository.findByUserId(user.getId()).ifPresent(dbCart -> {
                dbCart.getItems().clear();
                cartRepository.save(dbCart);
            });
        }
    }

    public void clearCart(HttpSession session) {
        clearCart(session, null);
    }

    /**
     * Apply coupon discount to session cart.
     */
    public boolean applyCoupon(HttpSession session, String couponCode) {
        ShoppingCart cart = getCart(session);
        if (cart.isEmpty() || couponCode == null || couponCode.isBlank()) {
            return false;
        }

        Optional<Coupon> couponOpt = couponService.validateCoupon(couponCode, cart.getSubtotal());
        if (couponOpt.isPresent()) {
            double discount = couponOpt.get().calculateDiscount(cart.getSubtotal());
            cart.applyCoupon(couponOpt.get().getCode(), discount);
            return true;
        }
        return false;
    }

    /**
     * Remove applied coupon.
     */
    public void removeCoupon(HttpSession session) {
        ShoppingCart cart = getCart(session);
        cart.clearCoupon();
    }

    /**
     * Get the total item count currently in the cart.
     */
    public int getCartItemCount(HttpSession session) {
        return getCart(session).getTotalQuantity();
    }

    /**
     * Synchronize session cart to user's database cart record.
     */
    @Transactional
    public void syncToDatabase(User user, ShoppingCart sessionCart) {
        if (user == null || user.getId() == null) return;

        Cart dbCart = cartRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Cart newCart = new Cart(user);
                    return cartRepository.save(newCart);
                });

        dbCart.getItems().clear();
        for (CartItem item : sessionCart.getItems()) {
            CartItem dbItem = new CartItem(dbCart, item.getProduct(), item.getQuantity());
            dbCart.getItems().add(dbItem);
        }
        cartRepository.save(dbCart);
    }

    /**
     * Load user's database cart into HTTP session upon login.
     */
    @Transactional
    public void loadCartFromDatabase(User user, HttpSession session) {
        if (user == null) return;

        ShoppingCart sessionCart = getCart(session);
        sessionCart.clear();
        Optional<Cart> dbCartOpt = cartRepository.findByUserId(user.getId());
        if (dbCartOpt.isPresent()) {
            Cart dbCart = dbCartOpt.get();
            for (CartItem dbItem : dbCart.getItems()) {
                if (dbItem.getProduct() != null) {
                    sessionCart.addItem(dbItem.getProduct(), dbItem.getQuantity());
                }
            }
        }
    }
}
