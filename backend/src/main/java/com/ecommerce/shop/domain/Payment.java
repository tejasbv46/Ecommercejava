package com.ecommerce.shop.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="payments",uniqueConstraints=@UniqueConstraint(name="uk_payment_reference",columnNames="reference"),indexes={@Index(name="idx_payment_order",columnList="order_id"),@Index(name="idx_payment_gateway_order",columnList="gateway_order_id")})
public class Payment {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false,unique=true) private PurchaseOrder order;
    @Column(nullable=false,length=50) private String reference;
    @Column(nullable=false,length=30) private String method="MOCK";
    @Column(nullable=false,precision=12,scale=2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private PaymentStatus status=PaymentStatus.PENDING;
    @Column(name="gateway_provider",nullable=false,length=30) private String gatewayProvider="SANDBOX";
    @Column(name="gateway_order_id",length=80) private String gatewayOrderId;
    @Column(name="gateway_payment_id",length=80) private String gatewayPaymentId;
    @Column(name="gateway_signature",length=128) private String gatewaySignature;
    @Column(nullable=false) private Instant createdAt=Instant.now();
    @Column(nullable=false) private Instant updatedAt=Instant.now();
    protected Payment() { }
    public Payment(PurchaseOrder order,String reference,BigDecimal amount){this.order=order;this.reference=reference;this.amount=amount;}
    public UUID getId(){return id;} public PurchaseOrder getOrder(){return order;} public String getReference(){return reference;} public String getMethod(){return method;} public BigDecimal getAmount(){return amount;} public PaymentStatus getStatus(){return status;}
    public String getGatewayProvider(){return gatewayProvider;} public String getGatewayOrderId(){return gatewayOrderId;} public String getGatewayPaymentId(){return gatewayPaymentId;} public String getGatewaySignature(){return gatewaySignature;}
    public Instant getCreatedAt(){return createdAt;}
    public void setStatus(PaymentStatus status){this.status=status;this.updatedAt=Instant.now();}
    public void attachGatewayOrder(String provider,String method,String gatewayOrderId){
        if(provider!=null&&!provider.isBlank())this.gatewayProvider=provider;
        if(method!=null&&!method.isBlank())this.method=method;
        this.gatewayOrderId=gatewayOrderId;
        this.updatedAt=Instant.now();
    }
    public void recordGatewaySettlement(String provider,String method,String gatewayPaymentId,String gatewaySignature,PaymentStatus status){
        if(provider!=null&&!provider.isBlank())this.gatewayProvider=provider;
        if(method!=null&&!method.isBlank())this.method=method;
        if(gatewayPaymentId!=null&&!gatewayPaymentId.isBlank())this.gatewayPaymentId=gatewayPaymentId;
        if(gatewaySignature!=null&&!gatewaySignature.isBlank())this.gatewaySignature=gatewaySignature;
        this.status=status;
        this.updatedAt=Instant.now();
    }
}
