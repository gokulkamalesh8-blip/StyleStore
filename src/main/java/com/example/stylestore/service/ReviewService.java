package com.example.stylestore.service;

import com.example.stylestore.dto.DashboardDtos.CreateReviewRequest;
import com.example.stylestore.dto.DashboardDtos.ProductPendingReviewDto;
import com.example.stylestore.dto.DashboardDtos.ProductReviewsResponse;
import com.example.stylestore.dto.DashboardDtos.ReviewDto;
import com.example.stylestore.entity.CustomerOrder;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.Review;
import com.example.stylestore.entity.User;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.CustomerOrderRepository;
import com.example.stylestore.repository.ProductRepository;
import com.example.stylestore.repository.ReviewRepository;
import com.example.stylestore.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final CustomerOrderRepository orderRepository;
    private final UserRepository userRepository;

    public ReviewService(
            ReviewRepository reviewRepository,
            ProductRepository productRepository,
            CustomerOrderRepository orderRepository,
            UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ReviewDto> getMyReviews(Long userId) {
        return reviewRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ProductPendingReviewDto> getPendingReviews(Long userId) {
        List<CustomerOrder> deliveredOrders = orderRepository.findByUserIdOrderByOrderDateDesc(userId).stream()
                .filter(o -> "DELIVERED".equalsIgnoreCase(o.getStatus()))
                .collect(Collectors.toList());

        Map<Long, ProductPendingReviewDto> pending = new LinkedHashMap<>();

        for (CustomerOrder o : deliveredOrders) {
            o.getItems().forEach(item -> {
                Product p = item.getProduct();
                if (p != null && !reviewRepository.existsByUserIdAndProductId(userId, p.getId())) {
                    pending.putIfAbsent(p.getId(), new ProductPendingReviewDto(
                            p.getId(),
                            p.getName(),
                            p.getImageUrl(),
                            o.getId(),
                            o.getOrderDate()
                    ));
                }
            });
        }

        return new ArrayList<>(pending.values());
    }

    @Transactional
    public ReviewDto createReview(Long userId, CreateReviewRequest req) {
        if (req.rating() == null || req.rating() < 1 || req.rating() > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5 stars");
        }

        if (reviewRepository.existsByUserIdAndProductId(userId, req.productId())) {
            throw new IllegalArgumentException("You have already reviewed this creation");
        }

        // Verify purchase: customer must have ordered this product and the order must be DELIVERED
        boolean hasDeliveredPurchase = orderRepository.findByUserIdOrderByOrderDateDesc(userId).stream()
                .filter(o -> "DELIVERED".equalsIgnoreCase(o.getStatus()))
                .flatMap(o -> o.getItems().stream())
                .anyMatch(item -> item.getProduct() != null && item.getProduct().getId().equals(req.productId()));

        if (!hasDeliveredPurchase) {
            throw new IllegalArgumentException("Reviews can only be submitted for verified delivered purchases");
        }

        User user = userRepository.getReferenceById(userId);
        Product product = productRepository.findById(req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        Review review = new Review();
        review.setUser(user);
        review.setProduct(product);
        review.setRating(req.rating());
        review.setTitle(req.title() != null ? req.title().trim() : null);
        review.setComment(req.comment() != null ? req.comment().trim() : "");
        review.setPhotoUrl(req.photoUrl() != null ? req.photoUrl().trim() : null);
        review.setVerifiedPurchase(true);

        return mapToDto(reviewRepository.save(review));
    }

    @Transactional
    public ReviewDto updateReview(Long userId, Long reviewId, CreateReviewRequest req) {
        Review review = reviewRepository.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));

        if (req.rating() != null && req.rating() >= 1 && req.rating() <= 5) {
            review.setRating(req.rating());
        }
        if (req.title() != null) {
            review.setTitle(req.title().trim());
        }
        if (req.comment() != null) {
            review.setComment(req.comment().trim());
        }
        if (req.photoUrl() != null) {
            review.setPhotoUrl(req.photoUrl().trim());
        }

        return mapToDto(reviewRepository.save(review));
    }

    @Transactional
    public void deleteReview(Long userId, Long reviewId) {
        Review review = reviewRepository.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
        reviewRepository.delete(review);
    }

    @Transactional
    public ReviewDto reportReview(Long reviewId, String reason) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
        review.setReportedCount(review.getReportedCount() + 1);
        if (reason != null && !reason.isBlank()) {
            review.setReportedReason(reason.trim());
        }
        return mapToDto(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public ProductReviewsResponse getProductReviews(Long productId) {
        List<ReviewDto> list = reviewRepository.findByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());

        Double avg = reviewRepository.getAverageRatingForProduct(productId);
        Long total = reviewRepository.getReviewCountForProduct(productId);

        return new ProductReviewsResponse(
                avg != null ? Math.round(avg * 10.0) / 10.0 : 0.0,
                total != null ? total : 0L,
                list
        );
    }

    private ReviewDto mapToDto(Review r) {
        String author = (r.getUser() != null && r.getUser().getName() != null)
                ? r.getUser().getName()
                : "Atelier Client";
        return new ReviewDto(
                r.getId(),
                r.getProduct().getId(),
                r.getProduct().getName(),
                r.getProduct().getImageUrl(),
                author,
                r.getRating(),
                r.getTitle(),
                r.getComment(),
                r.getPhotoUrl(),
                r.isVerifiedPurchase(),
                r.getReportedCount(),
                r.getCreatedAt()
        );
    }
}
