package com.example.stylestore.dto;

public class ProductImageDto {
    private Long id;
    private String imageUrl;
    private String viewType;
    private Integer sortOrder;

    public ProductImageDto() {}

    public ProductImageDto(Long id, String imageUrl, String viewType, Integer sortOrder) {
        this.id = id;
        this.imageUrl = imageUrl;
        this.viewType = viewType;
        this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getViewType() { return viewType; }
    public void setViewType(String viewType) { this.viewType = viewType; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
