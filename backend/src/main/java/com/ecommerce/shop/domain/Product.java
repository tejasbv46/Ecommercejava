package com.ecommerce.shop.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="products", indexes={@Index(name="idx_product_name",columnList="name"),@Index(name="idx_product_status_category",columnList="status,category_id")})
public class Product {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(nullable=false,length=160) private String name;
    @Column(nullable=false,length=4000) private String description;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal price;
    @Column(precision=12,scale=2) private BigDecimal discountPrice;
    @Column(length=100) private String brand;
    @Column(length=1000) private String imageUrl;
    @Column(nullable=false) private int stock;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ProductStatus status=ProductStatus.ACTIVE;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="category_id",nullable=false) private Category category;
    @Version private long version;
    @Column(nullable=false) private Instant createdAt=Instant.now();
    @Column(nullable=false) private Instant updatedAt=Instant.now();
    protected Product() { }
    public Product(String name,String description,BigDecimal price,BigDecimal discountPrice,String brand,String imageUrl,int stock,Category category){this.name=name;this.description=description;this.price=price;this.discountPrice=discountPrice;this.brand=brand;this.imageUrl=imageUrl;this.stock=stock;this.category=category;}
    @PreUpdate void touch(){updatedAt=Instant.now();}
    public UUID getId(){return id;} public String getName(){return name;} public String getDescription(){return description;} public BigDecimal getPrice(){return price;} public BigDecimal getDiscountPrice(){return discountPrice;} public String getBrand(){return brand;} public String getImageUrl(){return imageUrl;} public int getStock(){return stock;} public ProductStatus getStatus(){return status;} public Category getCategory(){return category;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
    public BigDecimal effectivePrice(){return discountPrice!=null?discountPrice:price;}
    public void update(String name,String description,BigDecimal price,BigDecimal discountPrice,String brand,String imageUrl,int stock,Category category,ProductStatus status){this.name=name;this.description=description;this.price=price;this.discountPrice=discountPrice;this.brand=brand;this.imageUrl=imageUrl;this.stock=stock;this.category=category;this.status=status;}
    public void changeStock(int delta){if(stock+delta<0)throw new IllegalStateException("Insufficient stock for "+name);stock+=delta;}
}
