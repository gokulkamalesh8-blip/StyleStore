package com.example.stylestore.service;

import com.example.stylestore.dto.ProductResponseDto;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.User;
import com.example.stylestore.entity.Wishlist;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.ProductRepository;
import com.example.stylestore.repository.UserRepository;
import com.example.stylestore.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ProductService productService;

    public WishlistService(
            WishlistRepository wishlistRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            ProductService productService) {
        this.wishlistRepository = wishlistRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.productService = productService;
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDto> getWishlist(Long userId) {
        List<Wishlist> wishlists = wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return wishlists.stream()
                .map(w -> productService.mapToDto(w.getProduct()))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Long> getWishlistIds(Long userId) {
        return wishlistRepository.findProductIdsByUserId(userId);
    }

    @Transactional
    public void addToWishlist(Long userId, Long productId) {
        if (wishlistRepository.existsByUserIdAndProductId(userId, productId)) {
            return;
        }

        User user = userRepository.getReferenceById(userId);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        wishlistRepository.save(new Wishlist(user, product));
    }

    @Transactional
    public void removeFromWishlist(Long userId, Long productId) {
        wishlistRepository.deleteByUserIdAndProductId(userId, productId);
    }

    @Transactional
    public List<Long> mergeWishlist(Long userId, List<Long> guestIds) {
        if (guestIds != null && !guestIds.isEmpty()) {
            User user = userRepository.getReferenceById(userId);
            for (Long pId : guestIds) {
                if (pId != null && !wishlistRepository.existsByUserIdAndProductId(userId, pId)) {
                    productRepository.findById(pId).ifPresent(p -> {
                        wishlistRepository.save(new Wishlist(user, p));
                    });
                }
            }
        }
        return getWishlistIds(userId);
    }
}
