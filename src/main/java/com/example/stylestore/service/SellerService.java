package com.example.stylestore.service;

import com.example.stylestore.dto.SellerDtos.*;
import com.example.stylestore.entity.*;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.*;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SellerService {

    private final SellerRepository sellerRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final CustomerOrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ReturnRequestRepository returnRepository;

    public SellerService(
            SellerRepository sellerRepository,
            UserRepository userRepository,
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            CustomerOrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ReturnRequestRepository returnRepository) {
        this.sellerRepository = sellerRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.returnRepository = returnRepository;
    }

    @Transactional
    public SellerProfileDto registerSeller(Long userId, RegisterSellerRequest req) {
        if (sellerRepository.existsByUserId(userId)) {
            throw new IllegalArgumentException("User is already registered as an Atelier partner / seller");
        }

        if (sellerRepository.existsByStoreNameIgnoreCase(req.storeName())) {
            throw new IllegalArgumentException("Store name is already taken by another brand partner");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Elevate user role if currently customer
        if ("ROLE_CUSTOMER".equalsIgnoreCase(user.getRole())) {
            user.setRole("ROLE_SELLER");
            userRepository.save(user);
        }

        Seller seller = new Seller();
        seller.setUser(user);
        seller.setStoreName(req.storeName().trim());
        seller.setStoreDescription(req.storeDescription() != null ? req.storeDescription().trim() : "");
        seller.setBusinessEmail(req.businessEmail() != null ? req.businessEmail().trim() : user.getEmail());
        seller.setBusinessPhone(req.businessPhone() != null ? req.businessPhone().trim() : user.getPhone());
        seller.setBusinessAddress(req.businessAddress() != null ? req.businessAddress().trim() : "");
        seller.setTaxIdGst(req.taxIdGst() != null ? req.taxIdGst().trim() : "GST-PENDING");
        seller.setBankAccountInfo(req.bankAccountInfo() != null ? req.bankAccountInfo().trim() : "");
        seller.setCommissionRate(new BigDecimal("10.00")); // Standard 10%
        seller.setVerificationStatus("VERIFIED"); // Auto-verify brand partner
        seller.setTotalRevenue(BigDecimal.ZERO);
        seller.setNetEarnings(BigDecimal.ZERO);

        return mapToProfileDto(sellerRepository.save(seller));
    }

    @Transactional(readOnly = true)
    public SellerProfileDto getSellerProfile(Long userId) {
        Seller seller = sellerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller account not found for this user"));
        return mapToProfileDto(seller);
    }

    @Transactional(readOnly = true)
    public List<SellerProductDto> getSellerProducts(Long userId) {
        Seller seller = getOrCreateDefaultSeller(userId);
        return productRepository.findBySellerIdOrderByCreatedAtDesc(seller.getId()).stream()
                .map(this::mapToProductDto)
                .collect(Collectors.toList());
    }

    @CacheEvict(value = {"products", "productById", "categories", "categoryById"}, allEntries = true)
    @Transactional
    public SellerProductDto addProduct(Long userId, UpsertSellerProductRequest req) {
        Seller seller = getOrCreateDefaultSeller(userId);

        Product p = new Product();
        p.setSeller(seller);
        p.setName(req.name().trim());
        p.setBrand(req.brand() != null && !req.brand().isBlank() ? req.brand().trim() : seller.getStoreName());
        p.setDescription(req.description() != null ? req.description().trim() : "");
        p.setPrice(req.price());
        p.setImageUrl(req.imageUrl() != null && !req.imageUrl().isBlank() ? req.imageUrl().trim() : "/images/default-garment.svg");
        p.setActive(true);

        if (req.categoryId() != null) {
            categoryRepository.findById(req.categoryId()).ifPresent(p::setCategory);
        }

        // Add variants for sizes & colors
        List<String> sizes = (req.sizes() != null && !req.sizes().isEmpty()) ? req.sizes() : List.of("M", "L", "XL");
        List<String> colors = (req.colors() != null && !req.colors().isEmpty()) ? req.colors() : List.of("Noir Black");
        int perVariantStock = (req.stock() != null && req.stock() > 0) ? Math.max(1, req.stock() / (sizes.size() * colors.size())) : 25;

        for (String sz : sizes) {
            for (String col : colors) {
                ProductVariant variant = new ProductVariant();
                variant.setSize(sz.trim());
                variant.setColor(col.trim());
                variant.setStockQuantity(perVariantStock);
                variant.setSku("STY-" + seller.getId() + "-" + sz.toUpperCase() + "-" + Math.abs(col.hashCode() % 1000));
                p.addVariant(variant);
            }
        }

        return mapToProductDto(productRepository.save(p));
    }

    @CacheEvict(value = {"products", "productById"}, allEntries = true)
    @Transactional
    public SellerProductDto updatePriceStock(Long userId, Long productId, UpdatePriceStockRequest req) {
        Seller seller = getOrCreateDefaultSeller(userId);
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        if (p.getSeller() == null || !p.getSeller().getId().equals(seller.getId())) {
            throw new IllegalArgumentException("Product does not belong to your store catalog");
        }

        if (req.price() != null && req.price().compareTo(BigDecimal.ZERO) > 0) {
            p.setPrice(req.price());
        }

        if (req.stock() != null && req.stock() >= 0) {
            int numVariants = Math.max(1, p.getVariants().size());
            int eachStock = req.stock() / numVariants;
            for (ProductVariant v : p.getVariants()) {
                v.setStockQuantity(eachStock);
            }
        }

        return mapToProductDto(productRepository.save(p));
    }

    @Transactional(readOnly = true)
    public List<SellerOrderItemDto> getSellerOrders(Long userId) {
        Seller seller = getOrCreateDefaultSeller(userId);
        List<Product> sellerProducts = productRepository.findBySellerId(seller.getId());
        Set<Long> productIds = sellerProducts.stream().map(Product::getId).collect(Collectors.toSet());

        List<CustomerOrder> allOrders = orderRepository.findAll();
        List<SellerOrderItemDto> list = new ArrayList<>();

        BigDecimal commissionRate = seller.getCommissionRate().divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);

        for (CustomerOrder o : allOrders) {
            for (OrderItem item : o.getItems()) {
                if (item.getProduct() != null && productIds.contains(item.getProduct().getId())) {
                    BigDecimal unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : BigDecimal.ZERO;
                    BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));
                    BigDecimal commission = itemTotal.multiply(commissionRate).setScale(2, RoundingMode.HALF_UP);
                    BigDecimal netSellerEarnings = itemTotal.subtract(commission);

                    list.add(new SellerOrderItemDto(
                            o.getId(),
                            item.getId(),
                            item.getProductName(),
                            item.getProduct().getImageUrl(),
                            item.getSize(),
                            item.getColor(),
                            item.getQuantity(),
                            unitPrice,
                            itemTotal,
                            commission,
                            netSellerEarnings,
                            o.getStatus(),
                            o.getCustomerName(),
                            o.getOrderDate()
                    ));
                }
            }
        }

        list.sort((a, b) -> b.orderDate().compareTo(a.orderDate()));
        return list;
    }

    @Transactional(readOnly = true)
    public List<SellerReturnDto> getSellerReturns(Long userId) {
        Seller seller = getOrCreateDefaultSeller(userId);
        List<Product> sellerProducts = productRepository.findBySellerId(seller.getId());
        Set<Long> productIds = sellerProducts.stream().map(Product::getId).collect(Collectors.toSet());

        return returnRepository.findAll().stream()
                .filter(r -> r.getOrderItem().getProduct() != null && productIds.contains(r.getOrderItem().getProduct().getId()))
                .map(r -> new SellerReturnDto(
                        r.getId(),
                        r.getOrder().getId(),
                        r.getOrderItem().getProductName(),
                        r.getOrderItem().getProduct().getImageUrl(),
                        r.getOrderItem().getSize(),
                        r.getOrderItem().getColor(),
                        r.getQuantity(),
                        r.getRequestType(),
                        r.getReason(),
                        r.getStatus(),
                        r.getPhotoUrl(),
                        r.getRequestedAt()
                ))
                .sorted((a, b) -> b.requestedAt().compareTo(a.requestedAt()))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public SellerAnalyticsDto getSellerAnalytics(Long userId) {
        Seller seller = getOrCreateDefaultSeller(userId);
        List<SellerOrderItemDto> orders = getSellerOrders(userId);
        List<SellerProductDto> products = getSellerProducts(userId);
        List<SellerReturnDto> returns = getSellerReturns(userId);

        BigDecimal grossSales = orders.stream()
                .map(SellerOrderItemDto::itemTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal marketplaceCommission = orders.stream()
                .map(SellerOrderItemDto::marketplaceCommission)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal netEarnings = grossSales.subtract(marketplaceCommission);

        long pendingOrders = orders.stream()
                .filter(o -> !"DELIVERED".equalsIgnoreCase(o.orderStatus()) && !"CANCELLED".equalsIgnoreCase(o.orderStatus()))
                .count();

        return new SellerAnalyticsDto(
                grossSales,
                marketplaceCommission,
                netEarnings,
                products.size(),
                orders.size(),
                pendingOrders,
                returns.size(),
                orders.stream().limit(8).collect(Collectors.toList()),
                products
        );
    }

    private Seller getOrCreateDefaultSeller(Long userId) {
        return sellerRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            Seller s = new Seller();
            s.setUser(user);
            s.setStoreName(user.getName() + " Atelier");
            s.setStoreDescription("Premier luxury fashion boutique curated for Regent StyleStore.");
            s.setBusinessEmail(user.getEmail());
            s.setBusinessPhone(user.getPhone() != null ? user.getPhone() : "+91 98765 43210");
            s.setTaxIdGst("GST29AABCS1429B1ZB");
            s.setCommissionRate(new BigDecimal("10.00"));
            s.setVerificationStatus("VERIFIED");
            s.setTotalRevenue(BigDecimal.ZERO);
            s.setNetEarnings(BigDecimal.ZERO);
            return sellerRepository.save(s);
        });
    }

    private SellerProfileDto mapToProfileDto(Seller s) {
        return new SellerProfileDto(
                s.getId(),
                s.getUser().getId(),
                s.getStoreName(),
                s.getStoreDescription(),
                s.getBusinessEmail(),
                s.getBusinessPhone(),
                s.getBusinessAddress(),
                s.getTaxIdGst(),
                s.getCommissionRate(),
                s.getVerificationStatus(),
                s.getTotalRevenue(),
                s.getNetEarnings(),
                s.getCreatedAt()
        );
    }

    private SellerProductDto mapToProductDto(Product p) {
        int totalStock = p.getVariants().stream().mapToInt(ProductVariant::getStockQuantity).sum();
        List<String> sizes = p.getVariants().stream().map(ProductVariant::getSize).distinct().collect(Collectors.toList());
        List<String> colors = p.getVariants().stream().map(ProductVariant::getColor).distinct().collect(Collectors.toList());
        String catName = p.getCategory() != null ? p.getCategory().getName() : "Unassigned";

        return new SellerProductDto(
                p.getId(),
                p.getName(),
                p.getBrand(),
                p.getDescription(),
                p.getPrice(),
                p.getImageUrl(),
                p.getCategory() != null ? p.getCategory().getId() : null,
                catName,
                totalStock,
                sizes,
                colors,
                p.isActive()
        );
    }
}
