package com.example.stylestore.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

@Entity
@Table(name = "product_images")
public class ProductImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnoreProperties("images")
    private Product product;

    @Column(name = "image_url", nullable = false, length = 500)
    private String imageUrl;

    @Column(name = "view_type", nullable = false, length = 40)
    private String viewType = "FRONT";

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    public ProductImage() {}

    public ProductImage(Product product, String imageUrl, String viewType, Integer sortOrder) {
        this.product = product;
        this.imageUrl = imageUrl;
        this.viewType = viewType != null ? viewType : "FRONT";
        this.sortOrder = sortOrder != null ? sortOrder : 0;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getViewType() { return viewType; }
    public void setViewType(String viewType) { this.viewType = viewType; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
