package com.ecommerce.shop.api;

import com.ecommerce.shop.domain.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public final class Api {
    private Api() { }
    public record RegisterRequest(@NotBlank @Size(max=120) String name,@NotBlank @Email @Size(max=190) String email,@NotBlank @Size(min=10,max=72) String password) { }
    public record LoginRequest(@NotBlank @Email String email,@NotBlank String password) { }
    public record UserView(UUID id,String name,String email,RoleName role,Instant createdAt) { }
    public record AuthView(String token,String tokenType,Instant expiresAt,UserView user) { }
    public record CategoryRequest(@NotBlank @Size(max=80) String name,@Size(max=500) String description) { }
    public record CategoryView(UUID id,String name,String description) { }
    public record ProductRequest(@NotBlank @Size(max=160) String name,@NotBlank @Size(max=4000) String description,@NotNull @DecimalMin("0.01") BigDecimal price,@DecimalMin("0.01") BigDecimal discountPrice,@Size(max=100) String brand,@Size(max=1000) String imageUrl,@Min(0) @Max(100000) int stock,@NotNull UUID categoryId,ProductStatus status) { }
    public record ProductView(UUID id,String name,String description,BigDecimal price,BigDecimal discountPrice,BigDecimal effectivePrice,String brand,String imageUrl,int stock,ProductStatus status,CategoryView category,Instant createdAt,Instant updatedAt) { }
    public record ProductPage(List<ProductView> content,int page,int size,long totalElements,int totalPages) { }
    public record CartAdd(@NotNull UUID productId,@Min(1) @Max(20) int quantity) { }
    public record CartQuantity(@Min(0) @Max(20) int quantity) { }
    public record CartItemView(UUID id,UUID productId,String name,String imageUrl,int quantity,BigDecimal unitPrice,BigDecimal listPrice,BigDecimal lineTotal,int availableStock) { }
    public record CartView(List<CartItemView> items,BigDecimal subtotal,BigDecimal savings,BigDecimal total) { }
    public record AddressRequest(@NotBlank @Size(max=100) String recipient,@NotBlank @Size(max=180) String line1,@Size(max=180) String line2,@NotBlank @Size(max=100) String city,@NotBlank @Size(max=100) String state,@NotBlank @Size(max=20) String postalCode,@NotBlank @Size(max=80) String country) { }
    public record AddressView(UUID id,String recipient,String line1,String line2,String city,String state,String postalCode,String country) { }
    public record CheckoutRequest(@NotNull UUID addressId) { }
    public record InitiatePaymentRequest(@NotNull UUID orderId) { }
    public record OrderItemView(UUID productId,String productName,int quantity,BigDecimal unitPrice,BigDecimal lineTotal) { }
    public record OrderView(UUID id,String paymentId,String orderNumber,BigDecimal total,String address,OrderStatus status,PaymentStatus paymentStatus,String paymentReference,List<OrderItemView> items,Instant createdAt) { }
    public record MockPaymentRequest(@NotNull PaymentStatus outcome) { }
    public record GatewayOrderRequest(@Size(max=30) String method) { }
    public record SandboxAuthorizeRequest(@NotNull PaymentStatus outcome,@NotBlank @Size(max=30) String method,@Size(max=120) String detail) { }
    public record SandboxAuthorizeResponse(String gatewayOrderId,String gatewayPaymentId,String gatewaySignature,String method,PaymentStatus outcome) { }
    public record GatewayVerifyRequest(@NotBlank String gatewayOrderId,@NotBlank String gatewayPaymentId,@NotBlank String gatewaySignature,@Size(max=30) String method) { }
    public record GatewayFailRequest(@Size(max=80) String gatewayPaymentId,@Size(max=30) String method,@Size(max=200) String reason) { }
    public record PaymentView(UUID id,UUID orderId,String orderNumber,String reference,String method,BigDecimal amount,PaymentStatus status,String gatewayProvider,String gatewayOrderId,String gatewayPaymentId,String checkoutKeyId,boolean liveGatewayConfigured,Instant createdAt) { }
    public record StatusRequest(@NotNull OrderStatus status) { }
    public record DashboardView(long customers,long products,long orders,long pendingOrders,BigDecimal sales) { }
    public record Message(String message) { }
}
