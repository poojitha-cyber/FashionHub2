package com.example.ecommerce.service;

import com.example.ecommerce.model.Coupon;
import com.example.ecommerce.repository.CouponRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class CouponService {

    private final CouponRepository couponRepository;

    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    @PostConstruct
    @Transactional
    public void init() {
        if (couponRepository.count() == 0) {
            couponRepository.saveAll(List.of(
                    new Coupon("WELCOME50", 15.0, 0.0, 40.0, 50.0, true, LocalDate.now().plusMonths(6)),
                    new Coupon("FASHION100", 25.0, 0.0, 100.0, 100.0, true, LocalDate.now().plusMonths(6)),
                    new Coupon("MEESHO20", 20.0, 0.0, 50.0, 80.0, true, LocalDate.now().plusMonths(6))
            ));
        }
    }

    public Optional<Coupon> validateCoupon(String code, double subtotal) {
        if (code == null || code.isBlank()) return Optional.empty();
        Optional<Coupon> couponOpt = couponRepository.findByCodeIgnoreCaseAndActiveTrue(code.trim());
        if (couponOpt.isPresent()) {
            Coupon coupon = couponOpt.get();
            if (coupon.calculateDiscount(subtotal) > 0) {
                return Optional.of(coupon);
            }
        }
        return Optional.empty();
    }

    public List<Coupon> getAllCoupons() {
        return couponRepository.findAll();
    }

    public List<Coupon> getActiveCoupons() {
        return couponRepository.findAll().stream().filter(Coupon::isActive).toList();
    }

    @Transactional
    public Coupon saveCoupon(Coupon coupon) {
        return couponRepository.save(coupon);
    }

    @Transactional
    public void deleteCoupon(Long id) {
        couponRepository.deleteById(id);
    }

    @Transactional
    public void toggleCouponStatus(Long id) {
        couponRepository.findById(id).ifPresent(c -> {
            c.setActive(!c.isActive());
            couponRepository.save(c);
        });
    }
}
