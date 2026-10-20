package com.example.stylestore.config;

import com.example.stylestore.entity.Category;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.ProductVariant;
import com.example.stylestore.repository.CategoryRepository;
import com.example.stylestore.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public DataInitializer(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Override
    public void run(String... args) {
        if (categoryRepository.count() > 0) {
            return; // Data already seeded
        }

        // Seed Categories
        Category men = new Category("Men's Wear", "Contemporary shirts, trousers, t-shirts, and blazers.", "https://images.unsplash.com/photo-1617137984095-74e4e5e3613f?auto=format&fit=crop&w=800&q=80");
        Category women = new Category("Women's Wear", "Elegant dresses, chic tops, denim, and evening wear.", "https://images.unsplash.com/photo-1483985988355-763728e1935b?auto=format&fit=crop&w=800&q=80");
        Category footwear = new Category("Footwear", "Handcrafted leather sneakers, boots, and casual loafers.", "https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=800&q=80");
        Category accessories = new Category("Accessories", "Leather belts, bags, sunglasses, and minimal watches.", "https://images.unsplash.com/photo-1523293182086-7651a899d37f?auto=format&fit=crop&w=800&q=80");

        categoryRepository.saveAll(List.of(men, women, footwear, accessories));

        // 1. Classic Oxford Cotton Shirt (Men)
        Product shirt = new Product(
                "Classic Oxford Cotton Shirt",
                "Crafted from 100% breathable organic cotton with a tailored button-down collar. Perfect for semi-formal and casual outings.",
                new BigDecimal("1499.00"),
                "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=format&fit=crop&w=800&q=80",
                men,
                true
        );
        shirt.addVariant(new ProductVariant(shirt, "S", "White", "SHIRT-WHT-S", 15));
        shirt.addVariant(new ProductVariant(shirt, "M", "White", "SHIRT-WHT-M", 25));
        shirt.addVariant(new ProductVariant(shirt, "L", "White", "SHIRT-WHT-L", 20));
        shirt.addVariant(new ProductVariant(shirt, "XL", "Navy Blue", "SHIRT-NVY-XL", 12));
        shirt.addVariant(new ProductVariant(shirt, "M", "Navy Blue", "SHIRT-NVY-M", 18));

        // 2. Slim Fit Stretch Chinos (Men)
        Product chinos = new Product(
                "Slim Fit Stretch Chinos",
                "Premium combed twill fabric blended with 2% elastane for flexible comfort throughout the day.",
                new BigDecimal("1899.00"),
                "https://images.unsplash.com/photo-1624378439575-d8705ad7ae80?auto=format&fit=crop&w=800&q=80",
                men,
                true
        );
        chinos.addVariant(new ProductVariant(chinos, "30", "Beige", "CHINO-BEI-30", 10));
        chinos.addVariant(new ProductVariant(chinos, "32", "Beige", "CHINO-BEI-32", 20));
        chinos.addVariant(new ProductVariant(chinos, "34", "Olive Green", "CHINO-OLV-34", 15));
        chinos.addVariant(new ProductVariant(chinos, "32", "Olive Green", "CHINO-OLV-32", 18));

        // 3. Floral Summer Maxi Dress (Women)
        Product dress = new Product(
                "Floral Summer Maxi Dress",
                "Flowing tiered silhouette with a delicate sweetheart neckline and vibrant botanical prints.",
                new BigDecimal("2299.00"),
                "https://images.unsplash.com/photo-1572804013309-59a88b7e92f1?auto=format&fit=crop&w=800&q=80",
                women,
                true
        );
        dress.addVariant(new ProductVariant(dress, "S", "Blush Pink", "DRESS-PNK-S", 8));
        dress.addVariant(new ProductVariant(dress, "M", "Blush Pink", "DRESS-PNK-M", 14));
        dress.addVariant(new ProductVariant(dress, "L", "Teal Floral", "DRESS-TEA-L", 10));

        // 4. Oversized Vintage Denim Jacket (Women)
        Product denim = new Product(
                "Oversized Vintage Denim Jacket",
                "Heavyweight stonewashed indigo denim with metallic brass buttons and drop-shoulder relaxed silhouette.",
                new BigDecimal("2799.00"),
                "https://images.unsplash.com/photo-1544441893-675973e31985?auto=format&fit=crop&w=800&q=80",
                women,
                true
        );
        denim.addVariant(new ProductVariant(denim, "S", "Washed Indigo", "DENIM-IND-S", 12));
        denim.addVariant(new ProductVariant(denim, "M", "Washed Indigo", "DENIM-IND-M", 16));
        denim.addVariant(new ProductVariant(denim, "L", "Washed Indigo", "DENIM-IND-L", 8));

        // 5. Urban Low-Top Leather Sneakers (Footwear)
        Product sneakers = new Product(
                "Urban Low-Top Leather Sneakers",
                "Supple nappa leather exterior with cushioned memory foam insole and slip-resistant vulcanized rubber cupsole.",
                new BigDecimal("3499.00"),
                "https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=800&q=80",
                footwear,
                true
        );
        sneakers.addVariant(new ProductVariant(sneakers, "UK 8", "All White", "SNK-WHT-8", 10));
        sneakers.addVariant(new ProductVariant(sneakers, "UK 9", "All White", "SNK-WHT-9", 15));
        sneakers.addVariant(new ProductVariant(sneakers, "UK 10", "All White", "SNK-WHT-10", 7));
        sneakers.addVariant(new ProductVariant(sneakers, "UK 9", "Midnight Black", "SNK-BLK-9", 12));

        // 6. Handcrafted Full-Grain Leather Belt (Accessories)
        Product belt = new Product(
                "Handcrafted Full-Grain Leather Belt",
                "Full-grain bridle leather with an antique brushed brass buckle. Built to age gracefully with a rich patina.",
                new BigDecimal("899.00"),
                "https://images.unsplash.com/photo-1624222247344-550fb60583dc?auto=format&fit=crop&w=800&q=80",
                accessories,
                true
        );
        belt.addVariant(new ProductVariant(belt, "32-36", "Tan Brown", "BELT-TAN-M", 30));
        belt.addVariant(new ProductVariant(belt, "36-40", "Tan Brown", "BELT-TAN-L", 25));
        belt.addVariant(new ProductVariant(belt, "32-36", "Matte Black", "BELT-BLK-M", 20));

        productRepository.saveAll(List.of(shirt, chinos, dress, denim, sneakers, belt));
    }
}
