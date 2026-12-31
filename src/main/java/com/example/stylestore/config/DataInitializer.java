package com.example.stylestore.config;

import com.example.stylestore.entity.*;
import com.example.stylestore.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@Profile("!prod")
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final PasswordEncoder passwordEncoder;
    private final CouponRepository couponRepository;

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
        ensureGalleryImagesForAllProducts();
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

    private Category ensureCategory(String name, String description, String imageUrl) {
        return categoryRepository.findAll().stream()
                .filter(c -> c.getName().equalsIgnoreCase(name))
                .findFirst()
                .map(existing -> {
                    if (existing.getImageUrl() == null || existing.getImageUrl().endsWith(".svg")) {
                        existing.setImageUrl(imageUrl);
                        return categoryRepository.save(existing);
                    }
                    return existing;
                })
                .orElseGet(() -> categoryRepository.save(new Category(name, description, imageUrl)));
    }

    private void seedCategoriesAndProducts() {
        Category men = ensureCategory(
                "Men's Wear",
                "Contemporary shirts, trousers, t-shirts, and blazers.",
                "https://images.unsplash.com/photo-1617137984095-74e4e5e3613f?auto=format&fit=crop&w=900&q=80");
        Category women = ensureCategory(
                "Women's Wear",
                "Elegant dresses, chic tops, denim, and evening wear.",
                "https://images.unsplash.com/photo-1483985988355-763728e1935b?auto=format&fit=crop&w=900&q=80");
        Category footwear = ensureCategory(
                "Footwear",
                "Handcrafted leather sneakers, boots, and casual loafers.",
                "https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=900&q=80");
        Category accessories = ensureCategory(
                "Accessories",
                "Leather belts, bags, sunglasses, and minimal watches.",
                "https://images.unsplash.com/photo-1523293182086-7651a899d37f?auto=format&fit=crop&w=900&q=80");

        // ── Men's Wear (9 products) ───────────────────────────────────────────
        upsertProduct("Classic Oxford Cotton Shirt", "Atelier Noir",
                "Crafted from 100% breathable organic cotton with a tailored button-down collar.",
                "1499.00", men,
                List.of("https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1617137984095-74e4e5e3613f?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1552374196-1ab2a1c593e8?auto=format&fit=crop&w=900&q=80"),
                new String[]{"S", "M", "L", "XL"}, new String[]{"White", "Navy Blue"}, "SHIRT");

        upsertProduct("Slim Fit Stretch Chinos", "Atelier Noir",
                "Combed twill blended with 2% elastane for tailored flexibility all day.",
                "1899.00", men,
                List.of("https://images.unsplash.com/photo-1624378439575-d8705ad7ae80?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1516257984-b1b4d707412e?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1490578474895-699cd4e2cf59?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1594938298603-c8148c4dae35?auto=format&fit=crop&w=900&q=80"),
                new String[]{"30", "32", "34", "36"}, new String[]{"Beige", "Olive Green"}, "CHINO");

        upsertProduct("Savile Double-Breasted Wool Blazer", "Atelier Noir",
                "Structured Italian virgin wool blazer with horn buttons and cupro lining.",
                "8999.00", men,
                List.of("https://images.unsplash.com/photo-1507679799987-c73779587ccf?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1594938298603-c8148c4dae35?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1617137984095-74e4e5e3613f?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1490578474895-699cd4e2cf59?auto=format&fit=crop&w=900&q=80"),
                new String[]{"M", "L", "XL"}, new String[]{"Obsidian Black", "Charcoal Grey"}, "BLAZER");

        upsertProduct("Supima Heavyweight Crewneck Tee", "Vesper & Co",
                "320gsm long-staple Supima cotton jersey with reinforced ribbed collar.",
                "1299.00", men,
                List.of("https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1576566588028-4147f3842f27?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1552374196-1ab2a1c593e8?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1516257984-b1b4d707412e?auto=format&fit=crop&w=900&q=80"),
                new String[]{"S", "M", "L", "XL"}, new String[]{"White", "Midnight Black"}, "TEE");

        upsertProduct("Milano Merino Turtleneck Knit", "Maison Obsidian",
                "Fine-gauge extra-fine Merino wool sweater engineered for layering.",
                "3499.00", men,
                List.of("https://images.unsplash.com/photo-1576566588028-4147f3842f27?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1591047139829-d91aecb6caea?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1507679799987-c73779587ccf?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1551028719-00167b16eac5?auto=format&fit=crop&w=900&q=80"),
                new String[]{"S", "M", "L", "XL"}, new String[]{"Charcoal Grey", "Navy Blue"}, "MERINO");

        upsertProduct("Atelier Lambskin Biker Jacket", "Eclipse Studio",
                "Full-grain vegetable-tanned lambskin with brushed gunmetal hardware.",
                "14999.00", men,
                List.of("https://images.unsplash.com/photo-1551028719-00167b16eac5?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1591047139829-d91aecb6caea?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1552374196-1ab2a1c593e8?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1490578474895-699cd4e2cf59?auto=format&fit=crop&w=900&q=80"),
                new String[]{"M", "L", "XL"}, new String[]{"Obsidian Black", "Tan Brown"}, "LEATHERJKT");

        upsertProduct("Cashmere Blend Overcoat", "Atelier Noir",
                "Longline architectural coat tailored in brushed wool-cashmere.",
                "12499.00", men,
                List.of("https://images.unsplash.com/photo-1591047139829-d91aecb6caea?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1507679799987-c73779587ccf?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1617137984095-74e4e5e3613f?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1594938298603-c8148c4dae35?auto=format&fit=crop&w=900&q=80"),
                new String[]{"M", "L", "XL"}, new String[]{"Beige", "Midnight Black"}, "COAT");

        upsertProduct("Riviera Linen Resort Shirt", "Vesper & Co",
                "Relaxed camp-collar shirt woven from European flax linen.",
                "2199.00", men,
                List.of("https://images.unsplash.com/photo-1552374196-1ab2a1c593e8?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1516257984-b1b4d707412e?auto=format&fit=crop&w=900&q=80"),
                new String[]{"S", "M", "L", "XL"}, new String[]{"White", "Beige"}, "LINEN");

        upsertProduct("Pleated Wool Dress Trousers", "Atelier Noir",
                "High-rise tailored trousers with crisp front pleats and side adjusters.",
                "3299.00", men,
                List.of("https://images.unsplash.com/photo-1490578474895-699cd4e2cf59?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1624378439575-d8705ad7ae80?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1507679799987-c73779587ccf?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1594938298603-c8148c4dae35?auto=format&fit=crop&w=900&q=80"),
                new String[]{"30", "32", "34"}, new String[]{"Charcoal Grey", "Obsidian Black"}, "TROUSER");

        // ── Women's Wear (9 products) ─────────────────────────────────────────
        upsertProduct("Floral Summer Maxi Dress", "Maison Obsidian",
                "Flowing tiered silhouette with sweetheart neckline and botanical prints.",
                "2299.00", women,
                List.of("https://images.unsplash.com/photo-1572804013309-59a88b7e92f1?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1496747611176-843222e1e57c?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1483985988355-763728e1935b?auto=format&fit=crop&w=900&q=80"),
                new String[]{"XS", "S", "M", "L"}, new String[]{"Blush Pink", "Teal Floral"}, "MAXI");

        upsertProduct("Oversized Vintage Denim Jacket", "Eclipse Studio",
                "Heavyweight stonewashed indigo denim with brass hardware.",
                "2799.00", women,
                List.of("https://images.unsplash.com/photo-1544441893-675973e31985?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1551488831-00ddcb6c6bd3?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1509631179647-0177331693ae?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1485968579580-b6d095142e6e?auto=format&fit=crop&w=900&q=80"),
                new String[]{"S", "M", "L"}, new String[]{"Washed Indigo", "Midnight Black"}, "DENIM");

        upsertProduct("Noir Silk Slip Evening Gown", "Maison Obsidian",
                "Bias-cut 22-momme mulberry silk satin with delicate cowl neckline.",
                "7499.00", women,
                List.of("https://images.unsplash.com/photo-1539008835657-9e8e9680c956?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1595777457583-95e059d581b8?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1469334031218-e382a71b716b?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1483985988355-763728e1935b?auto=format&fit=crop&w=900&q=80"),
                new String[]{"XS", "S", "M", "L"}, new String[]{"Obsidian Black", "Deep Burgundy"}, "GOWN");

        upsertProduct("Parisian Belted Trench Coat", "Atelier Noir",
                "Water-repellent cotton gabardine trench with storm flap and horn buckle.",
                "6999.00", women,
                List.of("https://images.unsplash.com/photo-1595777457583-95e059d581b8?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1485968579580-b6d095142e6e?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1581044777550-4cfa60707c03?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1509631179647-0177331693ae?auto=format&fit=crop&w=900&q=80"),
                new String[]{"S", "M", "L"}, new String[]{"Beige", "Olive Green"}, "TRENCH");

        upsertProduct("Tailored Wool Wrap Blazer", "Maison Obsidian",
                "Single-button hourglass blazer with satin peak lapels.",
                "5499.00", women,
                List.of("https://images.unsplash.com/photo-1551488831-00ddcb6c6bd3?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1581044777550-4cfa60707c03?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1483985988355-763728e1935b?auto=format&fit=crop&w=900&q=80"),
                new String[]{"XS", "S", "M", "L"}, new String[]{"Midnight Noir", "White"}, "WBLAZER");

        upsertProduct("Cashmere Ribbed Cardigan", "Vesper & Co",
                "Ultra-soft brushed cashmere cardigan with mother-of-pearl buttons.",
                "4299.00", women,
                List.of("https://images.unsplash.com/photo-1581044777550-4cfa60707c03?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1496747611176-843222e1e57c?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1485968579580-b6d095142e6e?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?auto=format&fit=crop&w=900&q=80"),
                new String[]{"S", "M", "L"}, new String[]{"Blush Pink", "Beige"}, "CARDIGAN");

        upsertProduct("Draped Satin Midi Skirt", "Maison Obsidian",
                "Fluid A-line midi skirt crafted in heavyweight Japanese satin.",
                "2599.00", women,
                List.of("https://images.unsplash.com/photo-1509631179647-0177331693ae?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1539008835657-9e8e9680c956?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1469334031218-e382a71b716b?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1572804013309-59a88b7e92f1?auto=format&fit=crop&w=900&q=80"),
                new String[]{"XS", "S", "M", "L"}, new String[]{"Silver Mist", "Obsidian Black"}, "SKIRT");

        upsertProduct("Poplin Tie-Waist Shirt Dress", "Eclipse Studio",
                "Crisp Italian cotton poplin shirt dress with sculptural waist tie.",
                "3199.00", women,
                List.of("https://images.unsplash.com/photo-1496747611176-843222e1e57c?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1572804013309-59a88b7e92f1?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1544441893-675973e31985?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1483985988355-763728e1935b?auto=format&fit=crop&w=900&q=80"),
                new String[]{"S", "M", "L"}, new String[]{"White", "Navy Blue"}, "SDRESS");

        upsertProduct("Sculpted Bouclé Cropped Jacket", "Maison Obsidian",
                "Textured French bouclé tweed jacket with braided trim.",
                "5899.00", women,
                List.of("https://images.unsplash.com/photo-1469334031218-e382a71b716b?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1551488831-00ddcb6c6bd3?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1544441893-675973e31985?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1595777457583-95e059d581b8?auto=format&fit=crop&w=900&q=80"),
                new String[]{"XS", "S", "M"}, new String[]{"White", "Midnight Black"}, "BOUCLE");

        // ── Footwear (9 products) ─────────────────────────────────────────────
        upsertProduct("Urban Low-Top Leather Sneakers", "Vesper & Co",
                "Supple nappa leather exterior with memory foam insole and rubber cupsole.",
                "3499.00", footwear,
                List.of("https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1460353581641-37baddab0fa2?auto=format&fit=crop&w=900&q=80"),
                new String[]{"UK 8", "UK 9", "UK 10"}, new String[]{"All White", "Midnight Black"}, "SNK");

        upsertProduct("Goodyear Welted Chelsea Boots", "Atelier Noir",
                "Hand-burnished calfskin Chelsea boots with elastic side gussets.",
                "7899.00", footwear,
                List.of("https://images.unsplash.com/photo-1608256246200-53e635b5b65f?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1614252235316-8c857d38b5f4?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1543163521-1bf539c55dd2?auto=format&fit=crop&w=900&q=80"),
                new String[]{"UK 8", "UK 9", "UK 10"}, new String[]{"Obsidian Black", "Tan Brown"}, "CHELSEA");

        upsertProduct("Florence Suede Penny Loafers", "Atelier Noir",
                "Unlined Italian suede loafers with hand-stitched apron toe.",
                "5299.00", footwear,
                List.of("https://images.unsplash.com/photo-1614252235316-8c857d38b5f4?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1608256246200-53e635b5b65f?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=format&fit=crop&w=900&q=80"),
                new String[]{"UK 7", "UK 8", "UK 9", "UK 10"}, new String[]{"Tan Brown", "Navy Blue"}, "LOAFER");

        upsertProduct("Crimson Runner Performance Trainers", "Eclipse Studio",
                "Breathable knit upper with dual-density EVA cushioning.",
                "4199.00", footwear,
                List.of("https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1460353581641-37baddab0fa2?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1551107696-a4b0c5a0d9a2?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=format&fit=crop&w=900&q=80"),
                new String[]{"UK 8", "UK 9", "UK 10"}, new String[]{"Deep Burgundy", "Obsidian Black"}, "RUNNER");

        upsertProduct("Minimalist Court Canvas Sneakers", "Vesper & Co",
                "Organic heavyweight canvas sneakers with tonal stitching.",
                "2499.00", footwear,
                List.of("https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=900&q=80"),
                new String[]{"UK 7", "UK 8", "UK 9"}, new String[]{"All White", "Charcoal Grey"}, "COURT");

        upsertProduct("Milanese Stiletto Leather Pumps", "Maison Obsidian",
                "Pointed-toe Italian calfskin heels with cushioned leather footbed.",
                "5999.00", footwear,
                List.of("https://images.unsplash.com/photo-1543163521-1bf539c55dd2?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1608256246200-53e635b5b65f?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1614252235316-8c857d38b5f4?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=900&q=80"),
                new String[]{"UK 5", "UK 6", "UK 7"}, new String[]{"Obsidian Black", "Blush Pink"}, "PUMP");

        upsertProduct("Apex High-Top Leather Trainers", "Eclipse Studio",
                "Sculpted collar high-top sneakers in tumbled full-grain leather.",
                "4699.00", footwear,
                List.of("https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1551107696-a4b0c5a0d9a2?auto=format&fit=crop&w=900&q=80"),
                new String[]{"UK 8", "UK 9", "UK 10"}, new String[]{"All White", "Silver Mist"}, "HIGHTOP");

        upsertProduct("Aero Knit Marathon Runners", "Vesper & Co",
                "Lightweight engineered mesh runners with carbon-infused heel stabilizer.",
                "3899.00", footwear,
                List.of("https://images.unsplash.com/photo-1460353581641-37baddab0fa2?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1551107696-a4b0c5a0d9a2?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=format&fit=crop&w=900&q=80"),
                new String[]{"UK 8", "UK 9", "UK 10"}, new String[]{"Midnight Black", "All White"}, "AERO");

        upsertProduct("Heritage Pastel Retro Sneakers", "Vesper & Co",
                "Layered suede and leather retro sneakers with gum outsole.",
                "3699.00", footwear,
                List.of("https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1525966222134-fcfa99b8ae77?auto=format&fit=crop&w=900&q=80"),
                new String[]{"UK 7", "UK 8", "UK 9"}, new String[]{"All White", "Blush Pink"}, "RETRO");

        // ── Accessories (9 products) ──────────────────────────────────────────
        upsertProduct("Handcrafted Full-Grain Leather Belt", "Atelier Noir",
                "Bridle leather belt with antique brushed brass buckle.",
                "899.00", accessories,
                List.of("https://images.unsplash.com/photo-1624222247344-550fb60583dc?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1523293182086-7651a899d37f?auto=format&fit=crop&w=900&q=80"),
                new String[]{"32-36", "36-40"}, new String[]{"Tan Brown", "Matte Black"}, "BELT");

        upsertProduct("Noir Signature Eau de Parfum", "Maison Obsidian",
                "Woody amber fragrance blending Calabrian bergamot, oud, and vetiver.",
                "4499.00", accessories,
                List.of("https://images.unsplash.com/photo-1523293182086-7651a899d37f?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1524592094714-0f0654e20314?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1509941943102-10c232535736?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1611652022419-a9419f74343d?auto=format&fit=crop&w=900&q=80"),
                new String[]{"50ml", "100ml"}, new String[]{"Obsidian Black"}, "PARFUM");

        upsertProduct("Milano Structured Leather Tote", "Maison Obsidian",
                "Saffiano leather work tote with padded laptop sleeve and gold clasp.",
                "6499.00", accessories,
                List.of("https://images.unsplash.com/photo-1584917865442-de89df76afd3?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=900&q=80"),
                new String[]{"One Size"}, new String[]{"Obsidian Black", "Tan Brown"}, "TOTE");

        upsertProduct("Acetate Polarized Aviator Sunglasses", "Eclipse Studio",
                "Hand-finished Mazzucchelli acetate frames with UV400 polarized lenses.",
                "2999.00", accessories,
                List.of("https://images.unsplash.com/photo-1511499767150-a48a237f0083?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1509941943102-10c232535736?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1524592094714-0f0654e20314?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1611652022419-a9419f74343d?auto=format&fit=crop&w=900&q=80"),
                new String[]{"One Size"}, new String[]{"Matte Black", "Tan Brown"}, "SUNGLASS");

        upsertProduct("Chronograph Sapphire Dress Watch", "Atelier Noir",
                "316L brushed steel case with domed sapphire crystal and calfskin strap.",
                "11999.00", accessories,
                List.of("https://images.unsplash.com/photo-1524592094714-0f0654e20314?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1509941943102-10c232535736?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1611652022419-a9419f74343d?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1523293182086-7651a899d37f?auto=format&fit=crop&w=900&q=80"),
                new String[]{"40mm", "42mm"}, new String[]{"Obsidian Black", "Silver Mist"}, "WATCH");

        upsertProduct("Executive Pebble Leather Backpack", "Vesper & Co",
                "Minimalist 18L commuter backpack in water-resistant pebble grain leather.",
                "5799.00", accessories,
                List.of("https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1584917865442-de89df76afd3?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=900&q=80"),
                new String[]{"One Size"}, new String[]{"Midnight Black", "Charcoal Grey"}, "BACKPACK");

        upsertProduct("Saddle Crossbody Messenger Bag", "Atelier Noir",
                "Compact crossbody satchel with suede-lined interior and magnetic flap.",
                "4899.00", accessories,
                List.of("https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1584917865442-de89df76afd3?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1624222247344-550fb60583dc?auto=format&fit=crop&w=900&q=80"),
                new String[]{"One Size"}, new String[]{"Tan Brown", "Obsidian Black"}, "SATCHEL");

        upsertProduct("Vermeil Curb Link Necklace", "Maison Obsidian",
                "18k gold vermeil over recycled sterling silver with lobster clasp.",
                "2499.00", accessories,
                List.of("https://images.unsplash.com/photo-1611652022419-a9419f74343d?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1509941943102-10c232535736?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1524592094714-0f0654e20314?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1511499767150-a48a237f0083?auto=format&fit=crop&w=900&q=80"),
                new String[]{"18in", "20in"}, new String[]{"Silver Mist"}, "CHAIN");

        upsertProduct("Riviera Quilted Leather Handbag", "Maison Obsidian",
                "Diamond-quilted Nappa leather shoulder bag with detachable chain strap.",
                "6899.00", accessories,
                List.of("https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1584917865442-de89df76afd3?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=900&q=80",
                        "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=900&q=80"),
                new String[]{"One Size"}, new String[]{"Deep Burgundy", "Obsidian Black"}, "HANDBAG");
    }

    private void upsertProduct(
            String name,
            String brand,
            String description,
            String price,
            Category category,
            List<String> galleryUrls,
            String[] sizes,
            String[] colors,
            String skuPrefix) {

        Product product = productRepository.findByNameIgnoreCase(name).orElse(null);
        String primaryUrl = galleryUrls.get(0);
        String[] viewTypes = {"FRONT", "SIDE", "DETAIL", "MODEL", "BACK"};

        if (product == null) {
            product = new Product(name, description, new BigDecimal(price), primaryUrl, category, true);
            product.setBrand(brand);

            for (int i = 0; i < galleryUrls.size(); i++) {
                product.addImage(new ProductImage(product, galleryUrls.get(i), viewTypes[Math.min(i, viewTypes.length - 1)], i));
            }

            int idx = 1;
            for (String sz : sizes) {
                for (String col : colors) {
                    String sku = skuPrefix + "-" + sz.replaceAll("[^A-Za-z0-9]", "") + "-" + (idx++);
                    product.addVariant(new ProductVariant(product, sz, col, sku, 8 + (idx * 3) % 18));
                }
            }
            productRepository.save(product);
        } else {
            boolean dirty = false;
            if (product.getImageUrl() == null || product.getImageUrl().endsWith(".svg")) {
                product.setImageUrl(primaryUrl);
                dirty = true;
            }
            if (product.getImages() == null || product.getImages().isEmpty()) {
                for (int i = 0; i < galleryUrls.size(); i++) {
                    product.addImage(new ProductImage(product, galleryUrls.get(i), viewTypes[Math.min(i, viewTypes.length - 1)], i));
                }
                dirty = true;
            }
            if (dirty) {
                productRepository.save(product);
            }
        }
    }

    private void ensureProductBrands() {
        List<Product> products = productRepository.findAll();
        String[] brands = {"Atelier Noir", "Maison Obsidian", "Vesper & Co", "Eclipse Studio"};
        int idx = 0;
        for (Product p : products) {
            if (p.getBrand() == null || p.getBrand().isBlank()) {
                p.setBrand(brands[idx % brands.length]);
                productRepository.save(p);
                idx++;
            }
        }
    }

    private void ensureGalleryImagesForAllProducts() {
        List<Product> products = productRepository.findAll();
        String[] viewTypes = {"FRONT", "SIDE", "DETAIL", "MODEL"};
        List<String> menExtras = List.of(
                "https://images.unsplash.com/photo-1617137984095-74e4e5e3613f?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1594938298603-c8148c4dae35?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1507679799987-c73779587ccf?auto=format&fit=crop&w=900&q=80");
        List<String> womenExtras = List.of(
                "https://images.unsplash.com/photo-1483985988355-763728e1935b?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1515886657613-9f3515b0c78f?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1496747611176-843222e1e57c?auto=format&fit=crop&w=900&q=80");
        List<String> footwearExtras = List.of(
                "https://images.unsplash.com/photo-1549298916-b41d501d3772?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1560769629-975ec94e6a86?auto=format&fit=crop&w=900&q=80");
        List<String> accExtras = List.of(
                "https://images.unsplash.com/photo-1523293182086-7651a899d37f?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=900&q=80",
                "https://images.unsplash.com/photo-1509941943102-10c232535736?auto=format&fit=crop&w=900&q=80");

        for (Product p : products) {
            if (p.getImages() != null && p.getImages().size() >= 3) {
                continue;
            }
            String catName = p.getCategory() != null ? p.getCategory().getName().toLowerCase() : "";
            List<String> extras = catName.contains("women")
                    ? womenExtras
                    : catName.contains("foot")
                            ? footwearExtras
                            : catName.contains("access") ? accExtras : menExtras;

            if (p.getImages() == null || p.getImages().isEmpty()) {
                String primary = (p.getImageUrl() != null && !p.getImageUrl().isBlank())
                        ? p.getImageUrl()
                        : extras.get(0);
                p.addImage(new ProductImage(p, primary, "FRONT", 0));
            }
            int order = p.getImages().size();
            for (String extra : extras) {
                if (order >= 4) break;
                boolean exists = p.getImages().stream().anyMatch(i -> extra.equals(i.getImageUrl()));
                if (!exists) {
                    p.addImage(new ProductImage(p, extra, viewTypes[Math.min(order, viewTypes.length - 1)], order));
                    order++;
                }
            }
            productRepository.save(p);
        }
    }
}
