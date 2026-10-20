package com.example.stylestore.dto;

public class ProductVariantDto {
    private Long id;
    private String size;
    private String color;
    private String sku;
    private Integer stockQuantity;

    public ProductVariantDto() {
    }

    public ProductVariantDto(Long id, String size, String color, String sku, Integer stockQuantity) {
        this.id = id;
        this.size = size;
        this.color = color;
        this.sku = sku;
        this.stockQuantity = stockQuantity;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }
}
