package com.ecommerce.shop.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity @Table(name="order_items")
public class OrderLine {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private PurchaseOrder order;
    @Column(name="product_id",nullable=false) private UUID productId;
    @Column(nullable=false,length=160) private String productName;
    @Column(nullable=false) private int quantity;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal unitPrice;
    protected OrderLine() { }
    OrderLine(PurchaseOrder order,UUID productId,String productName,int quantity,BigDecimal unitPrice){this.order=order;this.productId=productId;this.productName=productName;this.quantity=quantity;this.unitPrice=unitPrice;}
    public UUID getId(){return id;} public UUID getProductId(){return productId;} public String getProductName(){return productName;} public int getQuantity(){return quantity;} public BigDecimal getUnitPrice(){return unitPrice;}
}
