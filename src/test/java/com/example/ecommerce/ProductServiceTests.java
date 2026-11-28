package com.example.ecommerce;

import com.example.ecommerce.model.Product;
import com.example.ecommerce.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@org.springframework.test.context.TestExecutionListeners({
        org.springframework.test.context.web.ServletTestExecutionListener.class,
        org.springframework.test.context.support.DependencyInjectionTestExecutionListener.class,
        org.springframework.test.context.support.DirtiesContextTestExecutionListener.class
})
@DisplayName("ProductService Unit Tests")
class ProductServiceTests {

    @Autowired
    private ProductService productService;

    @Test
    @DisplayName("Should retrieve all catalog products")
    void testGetAllProducts() {
        List<Product> products = productService.getAllProducts();
        assertNotNull(products);
        assertTrue(products.size() >= 12, "Catalog should contain at least 12 sample items");
    }

    @Test
    @DisplayName("Should find product by existing ID")
    void testGetProductById() {
        List<Product> all = productService.getAllProducts();
        assertFalse(all.isEmpty());
        Product first = all.get(0);
        Optional<Product> productOpt = productService.getProductById(first.getId());
        assertTrue(productOpt.isPresent());
        assertEquals(first.getName(), productOpt.get().getName());
    }

    @Test
    @DisplayName("Should filter products by category")
    void testGetProductsByCategory() {
        List<Product> electronics = productService.getProductsByCategory("Electronics");
        assertFalse(electronics.isEmpty());
        assertTrue(electronics.stream().allMatch(p -> "Electronics".equalsIgnoreCase(p.getCategory())));

        List<Product> clothing = productService.getProductsByCategory("Clothing");
        assertFalse(clothing.isEmpty());

        List<Product> all = productService.getProductsByCategory("all");
        assertTrue(all.size() >= 12);
    }

    @Test
    @DisplayName("Should search products by keyword in name or description")
    void testSearchProducts() {
        List<Product> results = productService.searchProducts("jacket");
        assertFalse(results.isEmpty());
        assertTrue(results.get(0).getName().toLowerCase().contains("jacket"));

        List<Product> emptyQueryResults = productService.searchProducts("");
        assertTrue(emptyQueryResults.size() >= 12);
    }

    @Test
    @DisplayName("Should retrieve featured top-rated products")
    void testGetFeaturedProducts() {
        List<Product> featured = productService.getFeaturedProducts();
        assertNotNull(featured);
        assertFalse(featured.isEmpty());
    }
}
