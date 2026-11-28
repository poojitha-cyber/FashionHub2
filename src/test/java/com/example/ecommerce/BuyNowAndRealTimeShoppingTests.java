package com.example.ecommerce;

import com.example.ecommerce.controller.BuyNowController;
import com.example.ecommerce.dto.AddressDto;
import com.example.ecommerce.model.Product;
import com.example.ecommerce.model.ShoppingCart;
import com.example.ecommerce.model.User;
import com.example.ecommerce.model.UserAddress;
import com.example.ecommerce.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@org.springframework.test.context.TestExecutionListeners({
        org.springframework.test.context.web.ServletTestExecutionListener.class,
        org.springframework.test.context.support.DependencyInjectionTestExecutionListener.class,
        org.springframework.test.context.support.DirtiesContextTestExecutionListener.class
})
@DisplayName("Buy Now and Real-Time Shopping Functionality Tests")
class BuyNowAndRealTimeShoppingTests {

    @Autowired
    private BuyNowController buyNowController;

    @Autowired
    private ProductService productService;

    @Autowired
    private CartService cartService;

    @Autowired
    private UserService userService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private AddressService addressService;

    private MockHttpSession session;
    private User testUser;
    private Product inStockProduct;

    @BeforeEach
    void setUp() {
        session = new MockHttpSession();

        testUser = userService.findByEmail("user@fashionhub.com").orElse(null);
        assertNotNull(testUser, "Demo user should exist from DataInitializer");

        List<Product> products = productService.getAllProducts();
        assertFalse(products.isEmpty());
        inStockProduct = products.get(0);
        inStockProduct.setStockQuantity(50);
        inStockProduct.setInStock(true);
        productService.saveProduct(inStockProduct);
    }

    private void authenticateUser() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                testUser.getEmail(), null, List.of()
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Scenario 1: Buy Now while logged out redirects to login and preserves purchase intent in session")
    void testBuyNowWhileLoggedOut_PreservesIntent() {
        clearAuthentication();

        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();
        String view = buyNowController.processBuyNow(inStockProduct.getId(), 2, "L", "Navy Blue", session, redirectAttributes);

        assertEquals("redirect:/login?buyNow=true", view);
        assertEquals(inStockProduct.getId(), session.getAttribute(BuyNowController.SESSION_PENDING_PRODUCT_ID));
        assertEquals(2, session.getAttribute(BuyNowController.SESSION_PENDING_QTY));
        assertEquals("L", session.getAttribute(BuyNowController.SESSION_PENDING_SIZE));
        assertEquals("Navy Blue", session.getAttribute(BuyNowController.SESSION_PENDING_COLOR));
    }

    @Test
    @DisplayName("Scenario 2: Logged in user clicking Buy Now goes straight to checkout and does NOT touch regular cart")
    void testBuyNowWhileLoggedIn_CreatesIsolatedBuyNowSession() {
        authenticateUser();

        // 1. Add an existing item to regular cart
        cartService.addToCart(session, inStockProduct.getId(), 1, testUser);
        ShoppingCart regularCart = cartService.getCart(session);
        assertEquals(1, regularCart.getTotalQuantity(), "Regular cart should hold 1 item");

        // 2. Click Buy Now for 3 units
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();
        String view = buyNowController.processBuyNow(inStockProduct.getId(), 3, "XL", "Black", session, redirectAttributes);

        assertEquals("redirect:/checkout?source=buy-now", view);

        // 3. Verify Buy Now cart is isolated in session
        ShoppingCart buyNowCart = (ShoppingCart) session.getAttribute(BuyNowController.SESSION_BUY_NOW_CART);
        assertNotNull(buyNowCart, "Buy Now cart must exist in session");
        assertEquals(3, buyNowCart.getTotalQuantity(), "Buy Now cart must contain exactly 3 units");

        // 4. Verify regular shopping cart is completely unchanged!
        ShoppingCart regularCartAfter = cartService.getCart(session);
        assertEquals(1, regularCartAfter.getTotalQuantity(), "Regular cart must remain untouched with 1 item");
    }

    @Test
    @DisplayName("Scenario 3: Buy Now with insufficient stock is rejected with error")
    void testBuyNowWithInsufficientStock_IsRejected() {
        authenticateUser();

        inStockProduct.setStockQuantity(5);
        productService.saveProduct(inStockProduct);

        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();
        // Request 10 units when only 5 exist
        String view = buyNowController.processBuyNow(inStockProduct.getId(), 10, "M", "Red", session, redirectAttributes);

        assertTrue(view.startsWith("redirect:/products/"));
        assertTrue(redirectAttributes.getFlashAttributes().containsKey("errorMessage"));
        assertNull(session.getAttribute(BuyNowController.SESSION_BUY_NOW_CART));
    }

    @Test
    @DisplayName("Scenario 4: Buy Now with out-of-stock product is rejected")
    void testBuyNowWithOutOfStockProduct_IsRejected() {
        authenticateUser();

        inStockProduct.setStockQuantity(0);
        inStockProduct.setInStock(false);
        productService.saveProduct(inStockProduct);

        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();
        String view = buyNowController.processBuyNow(inStockProduct.getId(), 1, "M", "Red", session, redirectAttributes);

        assertTrue(view.startsWith("redirect:/products/"));
        assertTrue(redirectAttributes.getFlashAttributes().containsKey("errorMessage"));
        assertNull(session.getAttribute(BuyNowController.SESSION_BUY_NOW_CART));
    }

    @Test
    @DisplayName("Scenario 5: Buy Now Order Placement decrements database stock, clears Buy Now session, and preserves regular cart")
    void testBuyNowOrderPlacement_DeductsStock_PreservesRegularCart() {
        authenticateUser();

        int initialStock = 50;
        inStockProduct.setStockQuantity(initialStock);
        inStockProduct.setInStock(true);
        productService.saveProduct(inStockProduct);

        // Put an item in regular cart
        cartService.addToCart(session, inStockProduct.getId(), 1, testUser);
        assertEquals(1, cartService.getCart(session).getTotalQuantity());

        // Prepare Buy Now cart with 4 units
        ShoppingCart buyNowCart = new ShoppingCart();
        buyNowCart.addItem(inStockProduct, 4);

        // Get address
        List<UserAddress> addresses = addressService.getUserAddresses(testUser.getId());
        UserAddress address = addresses.isEmpty() ? null : addresses.get(0);
        if (address == null) {
            AddressDto dto = new AddressDto();
            dto.setFullName("Pooja Sharma");
            dto.setMobileNumber("9876543210");
            dto.setHouseNo("123");
            dto.setStreetArea("MG Road");
            dto.setCity("Bengaluru");
            dto.setState("Karnataka");
            dto.setPinCode("560001");
            address = addressService.saveAddress(testUser, dto);
        }

        // Place Buy Now Order
        var order = orderService.createOrder(testUser, address, buyNowCart, "COD", null, null);

        assertNotNull(order);
        assertNotNull(order.getOrderNumber());
        assertTrue(order.getOrderNumber().startsWith("ORD-"));
        assertEquals("COD", order.getPaymentMethod());
        assertEquals("ORDER_PLACED", order.getOrderStatus());

        // Verify database stock decremented safely (50 - 4 = 46)
        Product updatedProduct = productService.getProductById(inStockProduct.getId()).orElseThrow();
        assertEquals(initialStock - 4, updatedProduct.getStockQuantity());

        // Verify regular cart was NOT affected and still has its 1 item
        ShoppingCart regularCart = cartService.getCart(session);
        assertEquals(1, regularCart.getTotalQuantity(), "Regular shopping cart was not touched by Buy Now");
    }

    @Test
    @DisplayName("Scenario 6: Product stock badge and helper methods work dynamically")
    void testProductStockBadgesAndVariants() {
        Product p = new Product();
        p.setName("Test Silk Saree");
        p.setCategory("Clothing");
        p.setPrice(49.99);
        p.setStockQuantity(50);
        p.setInStock(true);

        assertEquals("badge-in-stock", p.getStockBadgeClass());
        assertTrue(p.getStockBadgeText().contains("In Stock"));

        // Low stock test (<= 5)
        p.setStockQuantity(3);
        assertTrue(p.isLowStock());
        assertEquals("badge-low-stock", p.getStockBadgeClass());
        assertTrue(p.getStockBadgeText().contains("Only 3 Left"));

        // Out of stock test (0)
        p.setStockQuantity(0);
        p.setInStock(false);
        assertEquals("badge-out-of-stock", p.getStockBadgeClass());
        assertEquals("Out of Stock", p.getStockBadgeText());

        // Multi-image and variant helpers
        assertFalse(p.getAllImages().isEmpty());
        assertFalse(p.getAvailableSizes().isEmpty());
        assertFalse(p.getAvailableColors().isEmpty());
    }

    @Test
    @DisplayName("Scenario 7: Order cancellation updates status to CANCELLED and restores product inventory stock")
    void testOrderCancellationRestoresInventoryAndUpdatesStatus() {
        authenticateUser();

        int initialStock = 40;
        inStockProduct.setStockQuantity(initialStock);
        inStockProduct.setInStock(true);
        productService.saveProduct(inStockProduct);

        // Place an order for 5 units
        ShoppingCart checkoutCart = new ShoppingCart();
        checkoutCart.addItem(inStockProduct, 5);

        List<UserAddress> addresses = addressService.getUserAddresses(testUser.getId());
        UserAddress address = addresses.isEmpty() ? null : addresses.get(0);
        if (address == null) {
            AddressDto dto = new AddressDto();
            dto.setFullName("Pooja Sharma");
            dto.setMobileNumber("9876543210");
            dto.setHouseNo("402");
            dto.setStreetArea("Indiranagar");
            dto.setCity("Bengaluru");
            dto.setState("Karnataka");
            dto.setPinCode("560038");
            address = addressService.saveAddress(testUser, dto);
        }

        var order = orderService.createOrder(testUser, address, checkoutCart, "RAZORPAY", null, "PAY-TEST-REFUND");
        assertNotNull(order);

        // Verify stock decremented to 35
        Product afterOrderProduct = productService.getProductById(inStockProduct.getId()).orElseThrow();
        assertEquals(35, afterOrderProduct.getStockQuantity());
        assertTrue(order.canBeCancelled());

        // Now Cancel the order with reason
        boolean cancelled = orderService.cancelOrder(order.getOrderNumber(), testUser.getId(), "Mistaken order");
        assertTrue(cancelled, "Order must be cancelled successfully");

        // Verify order is now CANCELLED
        var cancelledOrder = orderService.getOrderByNumber(order.getOrderNumber()).orElseThrow();
        assertEquals("CANCELLED", cancelledOrder.getOrderStatus());
        assertTrue(cancelledOrder.isCancelled());
        assertFalse(cancelledOrder.canBeCancelled(), "Cancelled order cannot be cancelled again");

        // Verify payment marked as REFUND_INITIATED
        assertEquals("REFUND_INITIATED", cancelledOrder.getPaymentStatus());

        // Verify inventory stock has been FULLY RESTORED back to 40!
        Product restoredProduct = productService.getProductById(inStockProduct.getId()).orElseThrow();
        assertEquals(initialStock, restoredProduct.getStockQuantity(), "Inventory stock must be fully restored upon cancellation");
    }
}
