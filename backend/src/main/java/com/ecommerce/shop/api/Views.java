package com.ecommerce.shop.api;

import com.ecommerce.shop.domain.*;
import com.ecommerce.shop.repository.PaymentRepository;
import java.math.BigDecimal;
import java.util.*;

public final class Views {
    private Views() { }
    public static Api.UserView user(Account a){return new Api.UserView(a.getId(),a.getName(),a.getEmail(),a.primaryRole(),a.getCreatedAt());}
    public static Api.CategoryView category(Category c){return new Api.CategoryView(c.getId(),c.getName(),c.getDescription());}
    public static Api.ProductView product(Product p){return new Api.ProductView(p.getId(),p.getName(),p.getDescription(),p.getPrice(),p.getDiscountPrice(),p.effectivePrice(),p.getBrand(),p.getImageUrl(),p.getStock(),p.getStatus(),category(p.getCategory()),p.getCreatedAt(),p.getUpdatedAt());}
    public static Api.AddressView address(Address a){return new Api.AddressView(a.getId(),a.getRecipient(),a.getLine1(),a.getLine2(),a.getCity(),a.getState(),a.getPostalCode(),a.getCountry());}
    public static Api.OrderView order(PurchaseOrder o,PaymentRepository payments){
        Payment p=payments.findByOrderId(o.getId()).orElse(null);
        return new Api.OrderView(o.getId(),p==null?null:p.getId().toString(),o.getOrderNumber(),o.getTotal(),o.getAddressSnapshot(),o.getStatus(),p==null?PaymentStatus.PENDING:p.getStatus(),p==null?null:p.getReference(),o.getItems().stream().map(i->new Api.OrderItemView(i.getProductId(),i.getProductName(),i.getQuantity(),i.getUnitPrice(),i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))).toList(),o.getCreatedAt());
    }
    public static Api.PaymentView payment(Payment p){return payment(p,null,false);}
    public static Api.PaymentView payment(Payment p,String checkoutKeyId,boolean liveConfigured){
        return new Api.PaymentView(p.getId(),p.getOrder().getId(),p.getOrder().getOrderNumber(),p.getReference(),p.getMethod(),p.getAmount(),p.getStatus(),p.getGatewayProvider(),p.getGatewayOrderId(),p.getGatewayPaymentId(),checkoutKeyId,liveConfigured,p.getCreatedAt());
    }
}
