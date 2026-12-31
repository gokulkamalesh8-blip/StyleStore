package com.example.stylestore.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "collection_products",
    uniqueConstraints = @UniqueConstraint(name = "uq_collection_product", columnNames = {"collection_id", "product_id"})
)
public class CollectionProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collection_id", nullable = false)
    private Collection collection;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private Integer position = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Collection getCollection() { return collection; }
    public void setCollection(Collection collection) { this.collection = collection; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public Integer getPosition() { return position; }
    public void setPosition(Integer position) { this.position = position; }
}
