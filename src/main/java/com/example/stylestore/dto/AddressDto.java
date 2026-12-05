package com.example.stylestore.dto;

import jakarta.validation.constraints.NotBlank;

public record AddressDto(
        Long id,
        @NotBlank(message = "Full name is required") String fullName,
        @NotBlank(message = "Phone number is required") String phone,
        @NotBlank(message = "Street address is required") String streetAddress,
        @NotBlank(message = "City is required") String city,
        @NotBlank(message = "State is required") String state,
        @NotBlank(message = "Postal code is required") String postalCode,
        String country,
        boolean isDefault
) {}
