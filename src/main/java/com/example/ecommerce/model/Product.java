package com.example.ecommerce.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Product model & JPA entity representing an item in the e-commerce store catalog.
 */
@Entity
@Table(name = "products")
public class Product implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private double price;

    private double originalPrice;

    private int discountPercent = 0;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(length = 1000)
    private String imageUrl;

    private double rating = 4.5;

    private int reviewsCount = 10;

    private boolean inStock = true;

    private int stockQuantity = 50;

    private boolean freeDelivery = true;

    private boolean isFeatured = false;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_features", joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "feature", length = 500)
    private List<String> features = new ArrayList<>();

    public Product() {
    }

    public Product(Long id, String name, String description, double price, String category,
                   String imageUrl, double rating, int reviewsCount, boolean inStock, List<String> features) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.originalPrice = Math.round(price * 1.35 * 100.0) / 100.0; // Auto-calculate ~25-35% MSRP discount
        this.discountPercent = (int) Math.round(((originalPrice - price) / originalPrice) * 100);
        this.category = category;
        this.imageUrl = imageUrl;
        this.rating = rating;
        this.reviewsCount = reviewsCount;
        this.inStock = inStock;
        this.stockQuantity = inStock ? 50 : 0;
        this.freeDelivery = true;
        this.features = features != null ? new ArrayList<>(features) : new ArrayList<>();
    }

    public Product(String name, String description, double price, double originalPrice, String category,
                   String imageUrl, double rating, int reviewsCount, boolean inStock, int stockQuantity,
                   boolean freeDelivery, List<String> features) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.originalPrice = originalPrice > price ? originalPrice : Math.round(price * 1.3 * 100.0) / 100.0;
        this.discountPercent = (int) Math.round(((this.originalPrice - price) / this.originalPrice) * 100);
        this.category = category;
        this.imageUrl = imageUrl;
        this.rating = rating;
        this.reviewsCount = reviewsCount;
        this.inStock = inStock;
        this.stockQuantity = stockQuantity;
        this.freeDelivery = freeDelivery;
        this.features = features != null ? new ArrayList<>(features) : new ArrayList<>();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
        if (this.originalPrice > this.price) {
            this.discountPercent = (int) Math.round(((this.originalPrice - price) / this.originalPrice) * 100);
        }
    }

    public double getOriginalPrice() {
        return originalPrice > 0 ? originalPrice : Math.round(price * 1.3 * 100.0) / 100.0;
    }

    public void setOriginalPrice(double originalPrice) {
        this.originalPrice = originalPrice;
        if (originalPrice > this.price && this.price > 0) {
            this.discountPercent = (int) Math.round(((originalPrice - this.price) / originalPrice) * 100);
        }
    }

    public int getDiscountPercent() {
        if (discountPercent <= 0 && getOriginalPrice() > price) {
            return (int) Math.round(((getOriginalPrice() - price) / getOriginalPrice()) * 100);
        }
        return discountPercent;
    }

    public void setDiscountPercent(int discountPercent) {
        this.discountPercent = discountPercent;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public int getReviewsCount() {
        return reviewsCount;
    }

    public void setReviewsCount(int reviewsCount) {
        this.reviewsCount = reviewsCount;
    }

    public boolean isInStock() {
        return inStock && stockQuantity > 0;
    }

    public void setInStock(boolean inStock) {
        this.inStock = inStock;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
        this.inStock = stockQuantity > 0;
    }

    public boolean isFreeDelivery() {
        return freeDelivery;
    }

    public void setFreeDelivery(boolean freeDelivery) {
        this.freeDelivery = freeDelivery;
    }

    public boolean isFeatured() {
        return isFeatured;
    }

    public void setFeatured(boolean featured) {
        isFeatured = featured;
    }

    public List<String> getFeatures() {
        return features != null ? features : new ArrayList<>();
    }

    public void setFeatures(List<String> features) {
        this.features = features != null ? features : new ArrayList<>();
    }

    public String getFormattedPrice() {
        return String.format("$%.2f", price);
    }

    public String getFormattedOriginalPrice() {
        return String.format("$%.2f", getOriginalPrice());
    }

    public boolean isLowStock() {
        return stockQuantity > 0 && stockQuantity <= 5;
    }

    public String getStockBadgeText() {
        if (!isInStock()) {
            return "Out of Stock";
        }
        if (isLowStock()) {
            return "🔥 Hurry, Only " + stockQuantity + " Left in Stock!";
        }
        return "In Stock (" + stockQuantity + " available) • Ready to Ship";
    }

    public String getStockBadgeClass() {
        if (!isInStock()) {
            return "badge-out-of-stock";
        }
        if (isLowStock()) {
            return "badge-low-stock";
        }
        return "badge-in-stock";
    }

    public List<String> getAllImages() {
        List<String> images = new ArrayList<>();
        if (imageUrl != null && !imageUrl.isBlank()) {
            images.add(imageUrl);
        }
        // Provide additional high-res alternate view angles based on product category
        if ("Clothing".equalsIgnoreCase(category)) {
            images.add("https://images.unsplash.com/photo-1523381210434-271e8be1f52b?auto=format&fit=crop&w=800&q=80");
            images.add("https://images.unsplash.com/photo-1489987707025-afc232f7ea0f?auto=format&fit=crop&w=800&q=80");
        } else if ("Footwear".equalsIgnoreCase(category)) {
            images.add("https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=800&q=80");
            images.add("https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=format&fit=crop&w=800&q=80");
        } else if ("Accessories".equalsIgnoreCase(category)) {
            images.add("https://images.unsplash.com/photo-1522335789203-aabd1fc54bc9?auto=format&fit=crop&w=800&q=80");
            images.add("https://images.unsplash.com/photo-1611085583191-a3b181a88401?auto=format&fit=crop&w=800&q=80");
        } else {
            images.add("https://images.unsplash.com/photo-1546435770-a3e426bf472b?auto=format&fit=crop&w=800&q=80");
            images.add("https://images.unsplash.com/photo-1572536147248-ac59a8abfa4b?auto=format&fit=crop&w=800&q=80");
        }
        return images;
    }

    public List<String> getAvailableSizes() {
        if ("Clothing".equalsIgnoreCase(category)) {
            return List.of("S", "M", "L", "XL", "XXL");
        } else if ("Footwear".equalsIgnoreCase(category)) {
            return List.of("UK 6", "UK 7", "UK 8", "UK 9", "UK 10");
        }
        return List.of("Free Size", "Standard");
    }

    public List<String> getAvailableColors() {
        if ("Clothing".equalsIgnoreCase(category)) {
            return List.of("Navy Blue", "Maroon", "Olive Green", "Classic Black");
        } else if ("Footwear".equalsIgnoreCase(category)) {
            return List.of("Triple Black", "Pure White", "Ash Grey");
        }
        return List.of("Midnight Black", "Silver Metallic", "Space Grey");
    }
}
