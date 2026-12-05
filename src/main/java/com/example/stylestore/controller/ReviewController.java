package com.example.stylestore.controller;

import com.example.stylestore.dto.DashboardDtos.ProductReviewsResponse;
import com.example.stylestore.dto.DashboardDtos.ReviewDto;
import com.example.stylestore.service.ReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/{id}/reviews")
    public ResponseEntity<ProductReviewsResponse> getProductReviews(@PathVariable Long id) {
        return ResponseEntity.ok(reviewService.getProductReviews(id));
    }

    @PostMapping("/reviews/{reviewId}/report")
    public ResponseEntity<ReviewDto> reportReview(
            @PathVariable Long reviewId,
            @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : "Flagged for moderation";
        return ResponseEntity.ok(reviewService.reportReview(reviewId, reason));
    }
}
