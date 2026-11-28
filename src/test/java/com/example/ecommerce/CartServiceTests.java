package com.example.ecommerce;

import com.example.ecommerce.model.Product;
import com.example.ecommerce.model.ShoppingCart;
import com.example.ecommerce.service.CartService;
import com.example.ecommerce.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@org.springframework.test.context.TestExecutionListeners({
        org.springframework.test.context.web.ServletTestExecutionListener.class,
        org.springframework.test.context.support.DependencyInjectionTestExecutionListener.class,
        org.springframework.test.context.support.DirtiesContextTestExecutionListener.class
})
@DisplayName("CartService Unit Tests")
class CartServiceTests {

    @Autowired
    private CartService cartService;

    @Autowired
    private ProductService productService;

    private MockHttpSession session;
    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        session = new MockHttpSession();
        List<Product> products = productService.getAllProducts();
        assertFalse(products.isEmpty());
        sampleProduct = products.get(0);
    }

    @Test
    @DisplayName("Should initialize an empty shopping cart in session")
    void testGetEmptyCart() {
        ShoppingCart cart = cartService.getCart(session);
        assertNotNull(cart);
        assertTrue(cart.isEmpty());
        assertEquals(0, cart.getTotalQuantity());
        assertEquals(0.0, cart.getTotal(), 0.001);
    }

    @Test
    @DisplayName("Should add product to cart and update quantities")
    void testAddToCart() {
        boolean added = cartService.addToCart(session, sampleProduct.getId(), 2);
        assertTrue(added);

        ShoppingCart cart = cartService.getCart(session);
        assertFalse(cart.isEmpty());
        assertEquals(2, cart.getTotalQuantity());
        assertEquals(1, cart.getItems().size());

        // Add 1 more of same product
        cartService.addToCart(session, sampleProduct.getId(), 1);
        assertEquals(3, cart.getTotalQuantity());
    }

    @Test
    @DisplayName("Should update quantity or remove item if set to 0")
    void testUpdateQuantity() {
        cartService.addToCart(session, sampleProduct.getId(), 3);
        cartService.updateQuantity(session, sampleProduct.getId(), 1);

        ShoppingCart cart = cartService.getCart(session);
        assertEquals(1, cart.getTotalQuantity());

        // Update to 0 removes the item
        cartService.updateQuantity(session, sampleProduct.getId(), 0);
        assertTrue(cart.isEmpty());
    }

    @Test
    @DisplayName("Should remove product from cart")
    void testRemoveFromCart() {
        List<Product> products = productService.getAllProducts();
        Product p1 = products.get(0);
        Product p2 = products.get(1);

        cartService.addToCart(session, p1.getId(), 1);
        cartService.addToCart(session, p2.getId(), 1);
        assertEquals(2, cartService.getCartItemCount(session));

        cartService.removeFromCart(session, p1.getId());
        assertEquals(1, cartService.getCartItemCount(session));
    }

    @Test
    @DisplayName("Should clear all items from cart")
    void testClearCart() {
        cartService.addToCart(session, sampleProduct.getId(), 2);
        assertFalse(cartService.getCart(session).isEmpty());

        cartService.clearCart(session);
        assertTrue(cartService.getCart(session).isEmpty());
        assertEquals(0, cartService.getCartItemCount(session));
    }
}
