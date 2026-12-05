package com.example.stylestore.config;

import com.example.stylestore.entity.*;
import com.example.stylestore.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final PasswordEncoder passwordEncoder;
    private final CouponRepository couponRepository;

    @Value("${app.media.base-url:/images}")
    private String mediaBaseUrl;

    public DataInitializer(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            AddressRepository addressRepository,
            PasswordEncoder passwordEncoder,
            CouponRepository couponRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.passwordEncoder = passwordEncoder;
        this.couponRepository = couponRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUsers();
        seedCategoriesAndProducts();
        ensureProductBrands();
        seedCoupons();
    }

    private void seedCoupons() {
        if (couponRepository.count() > 0) return;
        java.time.LocalDateTime nextYear = java.time.LocalDateTime.now().plusYears(1);
        couponRepository.saveAll(List.of(
                new Coupon("ATELIER10", "PERCENT", new BigDecimal("10"), new BigDecimal("1999"), new BigDecimal("1500"), 1000, nextYear),
                new Coupon("WELCOME500", "FIXED", new BigDecimal("500"), new BigDecimal("2499"), null, 1000, nextYear),
                new Coupon("FIRSTORDER", "PERCENT", new BigDecimal("15"), new BigDecimal("1499"), new BigDecimal("2000"), 500, nextYear)
        ));
    }

    private void seedUsers() {
        if (!userRepository.existsByEmail("admin@stylestore.com")) {
            User admin = new User();
            admin.setName("StyleStore Director");
            admin.setEmail("admin@stylestore.com");
            admin.setPassword(passwordEncoder.encode("Admin@123"));
            admin.setRole("ROLE_ADMIN");
            admin.setVerified(true);
            admin.setPhone("9876543210");
            userRepository.save(admin);
        }

        if (!userRepository.existsByEmail("customer@stylestore.com")) {
            User customer = new User();
            customer.setName("Gokul N");
            customer.setEmail("customer@stylestore.com");
            customer.setPassword(passwordEncoder.encode("Customer@123"));
            customer.setRole("ROLE_CUSTOMER");
            customer.setVerified(true);
            customer.setPhone("9876543210");
            User savedCust = userRepository.save(customer);

            Address addr = new Address();
            addr.setUser(savedCust);
            addr.setFullName("Gokul N");
            addr.setPhone("9876543210");
            addr.setStreetAddress("42 Obsidian Atelier Boulevard, Nungambakkam");
            addr.setCity("Chennai");
            addr.setState("Tamil Nadu");
            addr.setPostalCode("600034");
            addr.setCountry("India");
            addr.setDefault(true);
            addressRepository.save(addr);
        }
    }

    private void seedCategoriesAndProducts() {
        if (categoryRepository.count() > 0) {
            return; // Data already seeded
        }

        String mediaBase = mediaBaseUrl.endsWith("/") ? mediaBaseUrl.substring(0, mediaBaseUrl.length() - 1) : mediaBaseUrl;

        // Seed Categories
        Category men = new Category("Men's Wear", "Contemporary shirts, trousers, t-shirts, and blazers.", mediaBase + "/mens-wear.svg");
        Category women = new Category("Women's Wear", "Elegant dresses, chic tops, denim, and evening wear.", mediaBase + "/womens-wear.svg");
        Category footwear = new Category("Footwear", "Handcrafted leather sneakers, boots, and casual loafers.", mediaBase + "/footwear.svg");
        Category accessories = new Category("Accessories", "Leather belts, bags, sunglasses, and minimal watches.", mediaBase + "/accessories.svg");

        categoryRepository.saveAll(List.of(men, women, footwear, accessories));

        // 1. Classic Oxford Cotton Shirt (Men)
        Product shirt = new Product(
                "Classic Oxford Cotton Shirt",
                "Crafted from 100% breathable organic cotton with a tailored button-down collar. Perfect for semi-formal and casual outings.",
                new BigDecimal("1499.00"),
                mediaBase + "/oxford-shirt.svg",
                men,
                true
        );
        shirt.setBrand("Atelier Noir");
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
                mediaBase + "/stretch-chinos.svg",
                men,
                true
        );
        chinos.setBrand("Atelier Noir");
        chinos.addVariant(new ProductVariant(chinos, "30", "Beige", "CHINO-BEI-30", 10));
        chinos.addVariant(new ProductVariant(chinos, "32", "Beige", "CHINO-BEI-32", 20));
        chinos.addVariant(new ProductVariant(chinos, "34", "Olive Green", "CHINO-OLV-34", 15));
        chinos.addVariant(new ProductVariant(chinos, "32", "Olive Green", "CHINO-OLV-32", 18));

        // 3. Floral Summer Maxi Dress (Women)
        Product dress = new Product(
                "Floral Summer Maxi Dress",
                "Flowing tiered silhouette with a delicate sweetheart neckline and vibrant botanical prints.",
                new BigDecimal("2299.00"),
                mediaBase + "/summer-dress.svg",
                women,
                true
        );
        dress.setBrand("Maison Obsidian");
        dress.addVariant(new ProductVariant(dress, "S", "Blush Pink", "DRESS-PNK-S", 8));
        dress.addVariant(new ProductVariant(dress, "M", "Blush Pink", "DRESS-PNK-M", 14));
        dress.addVariant(new ProductVariant(dress, "L", "Teal Floral", "DRESS-TEA-L", 10));

        // 4. Oversized Vintage Denim Jacket (Women)
        Product denim = new Product(
                "Oversized Vintage Denim Jacket",
                "Heavyweight stonewashed indigo denim with metallic brass buttons and drop-shoulder relaxed silhouette.",
                new BigDecimal("2799.00"),
                mediaBase + "/denim-jacket.svg",
                women,
                true
        );
        denim.setBrand("Eclipse Studio");
        denim.addVariant(new ProductVariant(denim, "S", "Washed Indigo", "DENIM-IND-S", 12));
        denim.addVariant(new ProductVariant(denim, "M", "Washed Indigo", "DENIM-IND-M", 16));
        denim.addVariant(new ProductVariant(denim, "L", "Washed Indigo", "DENIM-IND-L", 8));

        // 5. Urban Low-Top Leather Sneakers (Footwear)
        Product sneakers = new Product(
                "Urban Low-Top Leather Sneakers",
                "Supple nappa leather exterior with cushioned memory foam insole and slip-resistant vulcanized rubber cupsole.",
                new BigDecimal("3499.00"),
                mediaBase + "/leather-sneakers.svg",
                footwear,
                true
        );
        sneakers.setBrand("Vesper & Co");
        sneakers.addVariant(new ProductVariant(sneakers, "UK 8", "All White", "SNK-WHT-8", 10));
        sneakers.addVariant(new ProductVariant(sneakers, "UK 9", "All White", "SNK-WHT-9", 15));
        sneakers.addVariant(new ProductVariant(sneakers, "UK 10", "All White", "SNK-WHT-10", 7));
        sneakers.addVariant(new ProductVariant(sneakers, "UK 9", "Midnight Black", "SNK-BLK-9", 12));

        // 6. Handcrafted Full-Grain Leather Belt (Accessories)
        Product belt = new Product(
                "Handcrafted Full-Grain Leather Belt",
                "Full-grain bridle leather with an antique brushed brass buckle. Built to age gracefully with a rich patina.",
                new BigDecimal("899.00"),
                mediaBase + "/leather-belt.svg",
                accessories,
                true
        );
        belt.setBrand("Atelier Noir");
        belt.addVariant(new ProductVariant(belt, "32-36", "Tan Brown", "BELT-TAN-M", 30));
        belt.addVariant(new ProductVariant(belt, "36-40", "Tan Brown", "BELT-TAN-L", 25));
        belt.addVariant(new ProductVariant(belt, "32-36", "Matte Black", "BELT-BLK-M", 20));

        productRepository.saveAll(List.of(shirt, chinos, dress, denim, sneakers, belt));
    }

    private void ensureProductBrands() {
        List<Product> products = productRepository.findAll();
        String[] brands = {"Atelier Noir", "Maison Obsidian", "Vesper & Co", "Eclipse Studio"};
        int i = 0;
        for (Product p : products) {
            if (p.getBrand() == null || p.getBrand().isBlank()) {
                p.setBrand(brands[i % brands.length]);
                productRepository.save(p);
            }
            i++;
        }
    }
}
