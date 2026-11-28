package com.example.ecommerce;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@org.springframework.test.context.TestExecutionListeners({
        org.springframework.test.context.web.ServletTestExecutionListener.class,
        org.springframework.test.context.support.DependencyInjectionTestExecutionListener.class,
        org.springframework.test.context.support.DirtiesContextTestExecutionListener.class
})
class EcommerceApplicationTests {

    @Test
    void contextLoads() {
        // Verifies the Spring Boot Application Context starts up without configuration errors
    }
}
