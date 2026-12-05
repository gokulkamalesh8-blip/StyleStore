package com.example.stylestore.controller;

import com.example.stylestore.entity.StockAlertSubscription;
import com.example.stylestore.exception.ResourceNotFoundException;
import com.example.stylestore.repository.ProductRepository;
import com.example.stylestore.repository.StockAlertRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class StockAlertController {

    private final StockAlertRepository stockAlertRepository;
    private final ProductRepository productRepository;

    public StockAlertController(
            StockAlertRepository stockAlertRepository,
            ProductRepository productRepository) {
        this.stockAlertRepository = stockAlertRepository;
        this.productRepository = productRepository;
    }

    @PostMapping("/{id}/stock-alert")
    public ResponseEntity<Map<String, String>> subscribeBackInStock(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product not found: " + id);
        }
        String email = body.get("email") != null ? body.get("email").trim().toLowerCase() : "";
        if (email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("Valid email address is required for stock alerts.");
        }
        String size = body.get("size");
        String color = body.get("color");

        if (!stockAlertRepository.existsByProductIdAndEmailIgnoreCaseAndNotifiedFalse(id, email)) {
            stockAlertRepository.save(new StockAlertSubscription(id, email, size, color));
        }

        return ResponseEntity.ok(Map.of(
                "message", "You're subscribed! We'll email " + email + " as soon as this piece is restocked."
        ));
    }
}
