package com.example.stylestore.mapper;

import com.example.stylestore.dto.ProductResponseDto;
import com.example.stylestore.dto.ProductVariantDto;
import com.example.stylestore.entity.Product;
import com.example.stylestore.entity.ProductVariant;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "brand", expression = "java(product.getBrand() != null ? product.getBrand() : \"Atelier Noir\")")
    @Mapping(target = "availableSizes", ignore = true)
    @Mapping(target = "availableColors", ignore = true)
    @Mapping(target = "totalStock", ignore = true)
    @Mapping(target = "inStock", ignore = true)
    @Mapping(target = "rating", ignore = true)
    @Mapping(target = "reviewCount", ignore = true)
    @Mapping(target = "galleryImages", ignore = true)
    @Mapping(target = "images", ignore = true)
    ProductResponseDto toDto(Product product);

    ProductVariantDto toVariantDto(ProductVariant variant);
}
