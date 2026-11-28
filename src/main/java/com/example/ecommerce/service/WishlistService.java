package com.example.ecommerce.service;

import com.example.ecommerce.model.Product;
import com.example.ecommerce.model.User;
import com.example.ecommerce.model.Wishlist;
import com.example.ecommerce.model.WishlistItem;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.repository.WishlistItemRepository;
import com.example.ecommerce.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final ProductRepository productRepository;

    public WishlistService(WishlistRepository wishlistRepository,
                           WishlistItemRepository wishlistItemRepository,
                           ProductRepository productRepository) {
        this.wishlistRepository = wishlistRepository;
        this.wishlistItemRepository = wishlistItemRepository;
        this.productRepository = productRepository;
    }

    public Wishlist getOrCreateWishlist(User user) {
        return wishlistRepository.findByUserId(user.getId())
                .orElseGet(() -> wishlistRepository.save(new Wishlist(user)));
    }

    public List<WishlistItem> getUserWishlistItems(Long userId) {
        Optional<Wishlist> wishlistOpt = wishlistRepository.findByUserId(userId);
        if (wishlistOpt.isEmpty()) {
            return Collections.emptyList();
        }
        return wishlistItemRepository.findByWishlistIdOrderByAddedAtDesc(wishlistOpt.get().getId());
    }

    public boolean isInWishlist(Long userId, Long productId) {
        if (userId == null || productId == null) return false;
        Optional<Wishlist> wishlistOpt = wishlistRepository.findByUserId(userId);
        return wishlistOpt.filter(w -> wishlistItemRepository.existsByWishlistIdAndProductId(w.getId(), productId)).isPresent();
    }

    public int getWishlistCount(Long userId) {
        if (userId == null) return 0;
        return getUserWishlistItems(userId).size();
    }

    @Transactional
    public boolean addToWishlist(User user, Long productId) {
        Wishlist wishlist = getOrCreateWishlist(user);
        if (wishlistItemRepository.existsByWishlistIdAndProductId(wishlist.getId(), productId)) {
            return false; // Already in wishlist
        }

        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isPresent()) {
            WishlistItem item = new WishlistItem(wishlist, productOpt.get());
            wishlistItemRepository.save(item);
            return true;
        }
        return false;
    }

    @Transactional
    public boolean removeFromWishlist(User user, Long productId) {
        Optional<Wishlist> wishlistOpt = wishlistRepository.findByUserId(user.getId());
        if (wishlistOpt.isPresent()) {
            wishlistItemRepository.deleteByWishlistIdAndProductId(wishlistOpt.get().getId(), productId);
            return true;
        }
        return false;
    }
}
