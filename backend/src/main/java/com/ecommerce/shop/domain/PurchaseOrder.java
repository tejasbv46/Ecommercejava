package com.ecommerce.shop.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity @Table(name="orders",uniqueConstraints={@UniqueConstraint(name="uk_order_number",columnNames="order_number"),@UniqueConstraint(name="uk_order_idempotency",columnNames={"owner_id","idempotency_key"})},indexes=@Index(name="idx_order_owner_created",columnList="owner_id,created_at"))
public class PurchaseOrder {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="order_number",nullable=false,length=32) private String orderNumber;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="owner_id",nullable=false) private Account owner;
    @Column(name="idempotency_key",nullable=false,length=100) private String idempotencyKey;
    @OneToMany(mappedBy="order",cascade=CascadeType.ALL,orphanRemoval=true) private List<OrderLine> items=new ArrayList<>();
    @Column(nullable=false,precision=12,scale=2) private BigDecimal total;
    @Column(nullable=false,length=800) private String addressSnapshot;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private OrderStatus status=OrderStatus.PENDING;
    @Column(nullable=false) private Instant createdAt=Instant.now();
    protected PurchaseOrder() { }
    public PurchaseOrder(String number,Account owner,String idempotencyKey,BigDecimal total,String addressSnapshot){this.orderNumber=number;this.owner=owner;this.idempotencyKey=idempotencyKey;this.total=total;this.addressSnapshot=addressSnapshot;}
    public UUID getId(){return id;} public String getOrderNumber(){return orderNumber;} public Account getOwner(){return owner;} public List<OrderLine> getItems(){return items;} public BigDecimal getTotal(){return total;} public String getAddressSnapshot(){return addressSnapshot;} public OrderStatus getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
    public void addItem(Product product,int quantity,BigDecimal price){items.add(new OrderLine(this,product.getId(),product.getName(),quantity,price));}
    public void setStatus(OrderStatus status){this.status=status;}
}
