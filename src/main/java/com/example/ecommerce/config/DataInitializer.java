package com.example.ecommerce.config;

import com.example.ecommerce.dto.AddressDto;
import com.example.ecommerce.model.User;
import com.example.ecommerce.repository.UserRepository;
import com.example.ecommerce.service.AddressService;
import com.example.ecommerce.service.CouponService;
import com.example.ecommerce.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AddressService addressService;
    private final ProductService productService;
    private final CouponService couponService;

    public DataInitializer(UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           AddressService addressService,
                           ProductService productService,
                           CouponService couponService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.addressService = addressService;
        this.productService = productService;
        this.couponService = couponService;
    }

    @Override
    public void run(String... args) {
        // Ensure catalog and coupons are initialized
        productService.init();
        couponService.init();

        // Seed Administrator Account if not present
        if (!userRepository.existsByEmail("admin@fashionhub.com")) {
            User admin = new User();
            admin.setEmail("admin@fashionhub.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setFullName("FashionHub Admin");
            admin.setPhone("9876543210");
            admin.setRole("ROLE_ADMIN");
            admin.setEnabled(true);
            admin.setCreatedAt(LocalDateTime.now());
            userRepository.save(admin);
            logger.info("Created Admin Account: admin@fashionhub.com / admin123");
        }

        // Seed Customer Demo Account if not present
        if (!userRepository.existsByEmail("user@fashionhub.com")) {
            User customer = new User();
            customer.setEmail("user@fashionhub.com");
            customer.setPassword(passwordEncoder.encode("user123"));
            customer.setFullName("Pooja Sharma");
            customer.setPhone("9876501234");
            customer.setRole("ROLE_USER");
            customer.setEnabled(true);
            customer.setCreatedAt(LocalDateTime.now());
            User savedCustomer = userRepository.save(customer);

            // Add sample delivery address for customer
            AddressDto address = new AddressDto();
            address.setFullName("Pooja Sharma");
            address.setMobileNumber("9876501234");
            address.setHouseNo("Flat 402, Lotus Residency");
            address.setStreetArea("MG Road, Indiranagar");
            address.setLandmark("Near Metro Station");
            address.setCity("Bengaluru");
            address.setState("Karnataka");
            address.setPinCode("560038");
            address.setAddressType("HOME");
            address.setDefault(true);
            addressService.saveAddress(savedCustomer, address);

            logger.info("Created Demo Customer Account: user@fashionhub.com / user123");
        }
    }
}
