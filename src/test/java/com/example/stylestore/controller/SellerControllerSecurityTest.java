package com.example.stylestore.controller;

import com.example.stylestore.dto.SellerDtos.SellerAnalyticsDto;
import com.example.stylestore.dto.SellerDtos.SellerProfileDto;
import com.example.stylestore.entity.User;
import com.example.stylestore.security.AppUserDetails;
import com.example.stylestore.security.JwtAuthenticationFilter;
import com.example.stylestore.security.SecurityConfig;
import com.example.stylestore.service.SellerService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SellerController.class)
@Import(SecurityConfig.class)
@DisplayName("SellerController — F-08B Role-Based Authorization")
class SellerControllerSecurityTest {

    @Autowired private MockMvc mockMvc;

    @MockBean private SellerService sellerService;
    @MockBean private JwtAuthenticationFilter jwtAuthenticationFilter;
    @MockBean private JwtDecoder jwtDecoder;

    private AppUserDetails customerPrincipal;
    private AppUserDetails sellerPrincipal;
    private AppUserDetails adminPrincipal;

    @BeforeEach
    void setUp() throws Exception {
        doAnswer(inv -> {
            FilterChain chain = inv.getArgument(2);
            chain.doFilter(inv.getArgument(0, ServletRequest.class), inv.getArgument(1, ServletResponse.class));
            return null;
        }).when(jwtAuthenticationFilter).doFilter(any(), any(), any());

        customerPrincipal = principal(1L, "cust@stylestore.com", "ROLE_CUSTOMER");
        sellerPrincipal = principal(2L, "seller@stylestore.com", "ROLE_SELLER");
        adminPrincipal = principal(3L, "admin@stylestore.com", "ROLE_ADMIN");

        when(sellerService.getSellerAnalytics(any())).thenReturn(
                new SellerAnalyticsDto(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0L, 0L, 0L, 0L, List.of(), List.of()));
        when(sellerService.getSellerOrders(any())).thenReturn(List.of());
        when(sellerService.getSellerReturns(any())).thenReturn(List.of());
        when(sellerService.registerSeller(eq(1L), any())).thenReturn(
                new SellerProfileDto(1L, 1L, "Atelier", "GST", "Mumbai", "9876543210", "s@a.com", "ACTIVE",
                        BigDecimal.TEN, "INR", BigDecimal.ZERO, BigDecimal.ZERO, null));
    }

    @Test
    @DisplayName("Unauthenticated users receive 401 on seller endpoints")
    void unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/seller/analytics")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/seller/products").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Authenticated CUSTOMER receives 403 on seller management endpoints")
    void customer_returns403OnSellerManagement() throws Exception {
        mockMvc.perform(get("/api/seller/analytics").with(user(customerPrincipal))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/seller/orders").with(user(customerPrincipal))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/seller/returns").with(user(customerPrincipal))).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/seller/products").with(user(customerPrincipal)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/seller/products/10").with(user(customerPrincipal)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Authenticated SELLER and ADMIN can access seller management endpoints")
    void sellerAndAdmin_allowed() throws Exception {
        mockMvc.perform(get("/api/seller/analytics").with(user(sellerPrincipal))).andExpect(status().isOk());
        mockMvc.perform(get("/api/seller/orders").with(user(sellerPrincipal))).andExpect(status().isOk());
        mockMvc.perform(get("/api/seller/returns").with(user(adminPrincipal))).andExpect(status().isOk());
        mockMvc.perform(post("/api/seller/products").with(user(sellerPrincipal)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Authenticated CUSTOMER can still access POST /api/seller/register")
    void customerCanRegisterAsSeller() throws Exception {
        mockMvc.perform(post("/api/seller/register").with(user(customerPrincipal)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
    }

    private static AppUserDetails principal(Long id, String email, String role) {
        User u = new User();
        u.setId(id);
        u.setEmail(email);
        u.setPassword("hashed");
        u.setRole(role);
        u.setVerified(true);
        return new AppUserDetails(u);
    }
}
