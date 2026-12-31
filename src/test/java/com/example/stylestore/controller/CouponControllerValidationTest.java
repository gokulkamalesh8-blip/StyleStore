package com.example.stylestore.controller;

import com.example.stylestore.exception.GlobalExceptionHandler;
import com.example.stylestore.service.CouponService;
import com.example.stylestore.service.CouponService.CouponValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("CouponController — F-08C Input Validation")
class CouponControllerValidationTest {

    @Mock
    private CouponService couponService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CouponController(couponService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("Valid coupon request returns 200")
    void validCoupon_returns200() throws Exception {
        when(couponService.validate("ATELIER10", new BigDecimal("2500")))
                .thenReturn(new CouponValidationResult(
                        "ATELIER10", "PERCENT", new BigDecimal("10"),
                        new BigDecimal("250"), new BigDecimal("2250"), "Applied"));

        mockMvc.perform(post("/api/coupons/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"ATELIER10\",\"subtotal\":2500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("ATELIER10"));
    }

    @Test
    @DisplayName("Blank coupon code returns 400")
    void blankCode_returns400() throws Exception {
        mockMvc.perform(post("/api/coupons/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"   \",\"subtotal\":1000}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Negative subtotal returns 400")
    void negativeSubtotal_returns400() throws Exception {
        mockMvc.perform(post("/api/coupons/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"ATELIER10\",\"subtotal\":-10}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Invalid numeric subtotal returns 400")
    void invalidNumericSubtotal_returns400() throws Exception {
        mockMvc.perform(post("/api/coupons/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"ATELIER10\",\"subtotal\":\"not-a-number\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Missing required fields return 400")
    void missingFields_returns400() throws Exception {
        mockMvc.perform(post("/api/coupons/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
