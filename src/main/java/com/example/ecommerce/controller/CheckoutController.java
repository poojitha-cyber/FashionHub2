package com.example.ecommerce.controller;

import com.example.ecommerce.dto.AddressDto;
import com.example.ecommerce.model.Order;
import com.example.ecommerce.model.ShoppingCart;
import com.example.ecommerce.model.User;
import com.example.ecommerce.model.UserAddress;
import com.example.ecommerce.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/checkout")
public class CheckoutController {

    public static final String SESSION_ORDER_TOKEN = "CHECKOUT_TOKEN";

    private final UserService userService;
    private final AddressService addressService;
    private final CartService cartService;
    private final OrderService orderService;
    private final CouponService couponService;

    @Value("${razorpay.key.id:rzp_test_FashionHubDemoKey}")
    private String razorpayKeyId;

    public CheckoutController(UserService userService,
                              AddressService addressService,
                              CartService cartService,
                              OrderService orderService,
                              CouponService couponService) {
        this.userService = userService;
        this.addressService = addressService;
        this.cartService = cartService;
        this.orderService = orderService;
        this.couponService = couponService;
    }

    private User getAuthenticatedUser() {
        return userService.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("User not authenticated"));
    }

    private boolean isBuyNowActive(String source, HttpSession session) {
        return "buy-now".equalsIgnoreCase(source)
                || (session.getAttribute(BuyNowController.SESSION_BUY_NOW_ACTIVE) != null
                && session.getAttribute(BuyNowController.SESSION_BUY_NOW_CART) != null);
    }

    private ShoppingCart resolveCheckoutCart(String source, HttpSession session) {
        if (isBuyNowActive(source, session)) {
            ShoppingCart buyNowCart = (ShoppingCart) session.getAttribute(BuyNowController.SESSION_BUY_NOW_CART);
            if (buyNowCart != null && !buyNowCart.isEmpty()) {
                return buyNowCart;
            }
        }
        return cartService.getCart(session);
    }

    @GetMapping
    public String checkoutPage(@RequestParam(required = false) String source,
                               HttpSession session,
                               Model model) {
        User user = getAuthenticatedUser();
        boolean isBuyNow = isBuyNowActive(source, session);
        ShoppingCart cart = resolveCheckoutCart(source, session);

        if (cart == null || cart.isEmpty()) {
            return isBuyNow ? "redirect:/" : "redirect:/cart";
        }

        List<UserAddress> addresses = addressService.getUserAddresses(user.getId());
        Optional<UserAddress> defaultAddress = addressService.getDefaultAddress(user.getId());

        // Generate idempotency order token
        String orderToken = UUID.randomUUID().toString();
        session.setAttribute(SESSION_ORDER_TOKEN, orderToken);

        model.addAttribute("cart", cart);
        model.addAttribute("addresses", addresses);
        model.addAttribute("selectedAddressId", defaultAddress.map(UserAddress::getId).orElse(addresses.isEmpty() ? null : addresses.get(0).getId()));
        model.addAttribute("newAddressDto", new AddressDto());
        model.addAttribute("activeCoupons", couponService.getActiveCoupons());
        model.addAttribute("razorpayKeyId", razorpayKeyId);
        model.addAttribute("isBuyNow", isBuyNow);
        model.addAttribute("checkoutSource", isBuyNow ? "buy-now" : "cart");
        model.addAttribute("orderToken", orderToken);

        return "checkout/index";
    }

    @PostMapping("/apply-coupon")
    public String applyCoupon(@RequestParam String couponCode,
                              @RequestParam(required = false) String source,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        boolean isBuyNow = isBuyNowActive(source, session);
        ShoppingCart cart = resolveCheckoutCart(source, session);

        if (cart != null && !cart.isEmpty()) {
            var couponOpt = couponService.validateCoupon(couponCode, cart.getSubtotal());
            if (couponOpt.isPresent()) {
                cart.applyCoupon(couponOpt.get().getCode(), couponOpt.get().calculateDiscount(cart.getSubtotal()));
                redirectAttributes.addFlashAttribute("successMessage", "Coupon \"" + couponCode.toUpperCase() + "\" applied successfully! 🎉");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Invalid coupon code or minimum order amount not met.");
            }
        }
        return "redirect:/checkout" + (isBuyNow ? "?source=buy-now" : "");
    }

    @PostMapping("/remove-coupon")
    public String removeCoupon(@RequestParam(required = false) String source,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        boolean isBuyNow = isBuyNowActive(source, session);
        ShoppingCart cart = resolveCheckoutCart(source, session);
        if (cart != null) {
            cart.clearCoupon();
        }
        redirectAttributes.addFlashAttribute("infoMessage", "Coupon removed.");
        return "redirect:/checkout" + (isBuyNow ? "?source=buy-now" : "");
    }

    @PostMapping("/place-order")
    public String placeOrder(@RequestParam Long addressId,
                             @RequestParam String paymentMethod,
                             @RequestParam(required = false) String transactionId,
                             @RequestParam(required = false) String source,
                             @RequestParam(required = false) String orderToken,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser();
        boolean isBuyNow = isBuyNowActive(source, session);
        ShoppingCart cart = resolveCheckoutCart(source, session);

        if (cart == null || cart.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Your checkout session is empty or expired.");
            return isBuyNow ? "redirect:/" : "redirect:/cart";
        }

        // Prevent duplicate order submission via token verification
        String activeToken = (String) session.getAttribute(SESSION_ORDER_TOKEN);
        if (activeToken != null && orderToken != null && !activeToken.equals(orderToken)) {
            redirectAttributes.addFlashAttribute("infoMessage", "Order has already been submitted or session updated.");
            return "redirect:/orders";
        }
        // Consume token to block immediate re-submits
        session.removeAttribute(SESSION_ORDER_TOKEN);

        Optional<UserAddress> addressOpt = addressService.getAddressByIdAndUser(addressId, user.getId());
        if (addressOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please select a valid delivery address.");
            return "redirect:/checkout" + (isBuyNow ? "?source=buy-now" : "");
        }

        String normalizedPaymentMethod = paymentMethod == null ? "COD" : paymentMethod.toUpperCase();
        if (!"COD".equals(normalizedPaymentMethod) && !"RAZORPAY".equals(normalizedPaymentMethod)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please select a valid payment method.");
            return "redirect:/checkout" + (isBuyNow ? "?source=buy-now" : "");
        }

        try {
            Order order = orderService.createOrder(
                    user,
                    addressOpt.get(),
                    cart,
                    normalizedPaymentMethod,
                    cart.getCouponCode(),
                    transactionId
            );

            if (isBuyNow) {
                // Clear ONLY the Buy Now session! Regular shopping cart remains completely intact!
                session.removeAttribute(BuyNowController.SESSION_BUY_NOW_CART);
                session.removeAttribute(BuyNowController.SESSION_BUY_NOW_ACTIVE);
            } else {
                // Regular cart checkout: clear session & DB cart
                cartService.clearCart(session, user);
            }

            redirectAttributes.addFlashAttribute("newOrderSuccess", true);
            return "redirect:/orders/" + order.getOrderNumber();
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to place order: " + ex.getMessage());
            return "redirect:/checkout" + (isBuyNow ? "?source=buy-now" : "");
        }
    }

    @PostMapping("/place-order/instant")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> placeOrderInstant(@RequestParam Long addressId,
                                                                  @RequestParam String paymentMethod,
                                                                  @RequestParam(required = false) String transactionId,
                                                                  @RequestParam(required = false) String source,
                                                                  HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        User user = getAuthenticatedUser();
        boolean isBuyNow = isBuyNowActive(source, session);
        ShoppingCart cart = resolveCheckoutCart(source, session);

        if (cart == null || cart.isEmpty()) {
            response.put("success", false);
            response.put("message", "Checkout session is empty.");
            return ResponseEntity.badRequest().body(response);
        }

        Optional<UserAddress> addressOpt = addressService.getAddressByIdAndUser(addressId, user.getId());
        if (addressOpt.isEmpty()) {
            response.put("success", false);
            response.put("message", "Please select a valid delivery address.");
            return ResponseEntity.badRequest().body(response);
        }

        String normalizedPaymentMethod = paymentMethod == null ? "COD" : paymentMethod.toUpperCase();
        if (!"COD".equals(normalizedPaymentMethod) && !"RAZORPAY".equals(normalizedPaymentMethod)) {
            response.put("success", false);
            response.put("message", "Please select a valid payment method.");
            return ResponseEntity.badRequest().body(response);
        }

        try {
            Order order = orderService.createOrder(
                    user,
                    addressOpt.get(),
                    cart,
                    normalizedPaymentMethod,
                    cart.getCouponCode(),
                    transactionId
            );

            if (isBuyNow) {
                session.removeAttribute(BuyNowController.SESSION_BUY_NOW_CART);
                session.removeAttribute(BuyNowController.SESSION_BUY_NOW_ACTIVE);
            } else {
                cartService.clearCart(session, user);
            }

            response.put("success", true);
            response.put("orderNumber", order.getOrderNumber());
            response.put("redirectUrl", "/orders/" + order.getOrderNumber());
            return ResponseEntity.ok(response);
        } catch (Exception ex) {
            response.put("success", false);
            response.put("message", ex.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/razorpay/verify")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> verifyRazorpayPayment(@RequestBody Map<String, String> payload,
                                                                     HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        User user = getAuthenticatedUser();
        String source = payload.get("source");
        boolean isBuyNow = isBuyNowActive(source, session);
        ShoppingCart cart = resolveCheckoutCart(source, session);

        if (cart == null || cart.isEmpty()) {
            response.put("success", false);
            response.put("message", "Checkout cart is empty");
            return ResponseEntity.badRequest().body(response);
        }

        String paymentId = payload.get("razorpay_payment_id");
        Long addressId = payload.containsKey("addressId") ? Long.parseLong(payload.get("addressId")) : null;

        if (addressId == null) {
            response.put("success", false);
            response.put("message", "Address is required");
            return ResponseEntity.badRequest().body(response);
        }

        Optional<UserAddress> addressOpt = addressService.getAddressByIdAndUser(addressId, user.getId());
        if (addressOpt.isEmpty()) {
            response.put("success", false);
            response.put("message", "Invalid address");
            return ResponseEntity.badRequest().body(response);
        }

        try {
            Order order = orderService.createOrder(
                    user,
                    addressOpt.get(),
                    cart,
                    "RAZORPAY",
                    cart.getCouponCode(),
                    paymentId != null ? paymentId : ("PAY-" + System.currentTimeMillis())
            );

            if (isBuyNow) {
                session.removeAttribute(BuyNowController.SESSION_BUY_NOW_CART);
                session.removeAttribute(BuyNowController.SESSION_BUY_NOW_ACTIVE);
            } else {
                cartService.clearCart(session, user);
            }

            response.put("success", true);
            response.put("orderNumber", order.getOrderNumber());
            response.put("redirectUrl", "/orders/" + order.getOrderNumber());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
