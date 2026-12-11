package com.ecommerce.shop.service;

import com.ecommerce.shop.api.*;
import com.ecommerce.shop.domain.*;
import com.ecommerce.shop.repository.*;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class MockPaymentService {
    private final PaymentRepository payments;
    private final ProductRepository products;
    private final CartRepository carts;
    private final OrderRepository orders;
    private final AccountService accounts;
    private final RazorpayGatewayClient gateway;

    public MockPaymentService(
            PaymentRepository payments,
            ProductRepository products,
            CartRepository carts,
            OrderRepository orders,
            AccountService accounts,
            RazorpayGatewayClient gateway) {
        this.payments = payments;
        this.products = products;
        this.carts = carts;
        this.orders = orders;
        this.accounts = accounts;
        this.gateway = gateway;
    }

    @Transactional(readOnly = true)
    public Api.PaymentView initiate(String email, UUID orderId) {
        PurchaseOrder o = orders.findWithItems(orderId)
                .filter(x -> x.getOwner().getEmail().equalsIgnoreCase(email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return payments.findByOrderId(o.getId())
                .map(this::toView)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
    }

    @Transactional(readOnly = true)
    public Api.PaymentView get(String email, UUID id) {
        Account owner = accounts.byEmail(email);
        Payment p = payments.findById(id)
                .filter(x -> x.getOrder().getOwner().getId().equals(owner.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        return toView(p);
    }

    @Transactional
    public Api.PaymentView createGatewayOrder(String email, UUID id, String preferredMethod) {
        Payment p = lockOwnedPayment(email, id);
        if (p.getStatus() != PaymentStatus.PENDING) {
            return toView(p);
        }
        String method = normalizeMethod(preferredMethod, gateway.isLiveConfigured() ? "RAZORPAY" : "UPI");
        if (gateway.isLiveConfigured()) {
            if (p.getGatewayOrderId() == null || p.getGatewayOrderId().isBlank() || p.getGatewayOrderId().startsWith("order_sbx_")) {
                String rzpOrderId = gateway.createOrder(p.getAmount(), p.getOrder().getOrderNumber(), p.getId(), p.getOrder().getId());
                p.attachGatewayOrder("RAZORPAY", method, rzpOrderId);
            } else {
                p.attachGatewayOrder("RAZORPAY", method, p.getGatewayOrderId());
            }
        } else {
            String orderId = (p.getGatewayOrderId() == null || p.getGatewayOrderId().isBlank())
                    ? "order_sbx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14)
                    : p.getGatewayOrderId();
            p.attachGatewayOrder("SANDBOX_GATEWAY", method, orderId);
        }
        return toView(p);
    }

    @Transactional
    public Api.SandboxAuthorizeResponse authorizeSandbox(String email, UUID id, Api.SandboxAuthorizeRequest req) {
        if (gateway.isLiveConfigured()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Live Razorpay gateway is active; complete payment in Razorpay Checkout");
        }
        Payment p = lockOwnedPayment(email, id);
        if (p.getStatus() != PaymentStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment has already been finalized");
        }
        String orderId = (p.getGatewayOrderId() == null || p.getGatewayOrderId().isBlank())
                ? "order_sbx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14)
                : p.getGatewayOrderId();
        String method = normalizeMethod(req.method(), "UPI");
        p.attachGatewayOrder("SANDBOX_GATEWAY", method, orderId);

        String payId = "pay_sbx_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        String signature = PaymentSignatureUtil.hmacSha256Hex(orderId + "|" + payId, gateway.sandboxSigningKey());
        return new Api.SandboxAuthorizeResponse(orderId, payId, signature, method, req.outcome());
    }

    @Transactional
    public Api.PaymentView verifyGatewayPayment(String email, UUID id, Api.GatewayVerifyRequest req) {
        Payment p = lockOwnedPayment(email, id);
        if (p.getStatus() != PaymentStatus.PENDING) {
            return toView(p);
        }
        if (p.getGatewayOrderId() == null || !p.getGatewayOrderId().equals(req.gatewayOrderId().trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Gateway order ID does not match this payment");
        }
        String secret = "RAZORPAY".equals(p.getGatewayProvider()) ? gateway.keySecret() : gateway.sandboxSigningKey();
        if (!PaymentSignatureUtil.verifyOrderSignature(req.gatewayOrderId().trim(), req.gatewayPaymentId().trim(), req.gatewaySignature().trim(), secret)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment signature verification failed");
        }
        String method = normalizeMethod(req.method(), p.getMethod());
        p.recordGatewaySettlement(p.getGatewayProvider(), method, req.gatewayPaymentId().trim(), req.gatewaySignature().trim(), PaymentStatus.SUCCESS);
        p.getOrder().setStatus(OrderStatus.CONFIRMED);
        clearPurchasedCart(p.getOrder());
        return toView(p);
    }

    @Transactional
    public Api.PaymentView failGatewayPayment(String email, UUID id, Api.GatewayFailRequest req) {
        Payment p = lockOwnedPayment(email, id);
        if (p.getStatus() != PaymentStatus.PENDING) {
            return toView(p);
        }
        String payId = req != null && req.gatewayPaymentId() != null && !req.gatewayPaymentId().isBlank()
                ? req.gatewayPaymentId().trim()
                : "pay_fail_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String method = normalizeMethod(req == null ? null : req.method(), p.getMethod());
        p.recordGatewaySettlement(p.getGatewayProvider(), method, payId, null, PaymentStatus.FAILED);
        p.getOrder().setStatus(OrderStatus.CANCELLED);
        restore(p.getOrder());
        return toView(p);
    }

    @Transactional
    public void handleRazorpayWebhook(String rawBody, String signatureHeader) {
        String webhookSecret = gateway.webhookSecret();
        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Razorpay webhook secret is not configured");
        }
        if (!PaymentSignatureUtil.verifyWebhookSignature(rawBody, signatureHeader, webhookSecret)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid webhook signature");
        }
        Map<String, Object> root = JsonParserFactory.getJsonParser().parseMap(rawBody);
        String event = Objects.toString(root.get("event"), "");
        Map<String, Object> entity = extractPaymentEntity(root);
        if (entity == null) {
            return;
        }
        String gatewayOrderId = Objects.toString(entity.get("order_id"), "");
        String gatewayPaymentId = Objects.toString(entity.get("id"), "");
        String method = Objects.toString(entity.get("method"), "RAZORPAY").toUpperCase(Locale.ROOT);
        if (gatewayOrderId.isBlank()) {
            return;
        }

        Optional<Payment> locked = payments.lockByGatewayOrderId(gatewayOrderId);
        if (locked.isEmpty()) {
            return;
        }
        Payment p = locked.get();
        if (p.getStatus() != PaymentStatus.PENDING) {
            return;
        }
        if ("payment.captured".equals(event) || "order.paid".equals(event)) {
            p.recordGatewaySettlement("RAZORPAY", normalizeMethod(method, "RAZORPAY"), gatewayPaymentId, signatureHeader, PaymentStatus.SUCCESS);
            p.getOrder().setStatus(OrderStatus.CONFIRMED);
            clearPurchasedCart(p.getOrder());
        } else if ("payment.failed".equals(event)) {
            p.recordGatewaySettlement("RAZORPAY", normalizeMethod(method, "RAZORPAY"), gatewayPaymentId, signatureHeader, PaymentStatus.FAILED);
            p.getOrder().setStatus(OrderStatus.CANCELLED);
            restore(p.getOrder());
        }
    }

    @Transactional
    public Api.PaymentView process(String email, UUID id, PaymentStatus requested) {
        if (requested == PaymentStatus.REFUNDED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Refunds are created only by order cancellation");
        }
        Payment p = lockOwnedPayment(email, id);
        PurchaseOrder order = p.getOrder();
        if (p.getStatus() != PaymentStatus.PENDING) {
            return toView(p); // repeated callback: no second stock or cart mutation
        }
        if (requested == PaymentStatus.PENDING) {
            return toView(p);
        }
        if (requested == PaymentStatus.SUCCESS) {
            p.setStatus(PaymentStatus.SUCCESS);
            order.setStatus(OrderStatus.CONFIRMED);
            clearPurchasedCart(order);
        } else {
            p.setStatus(PaymentStatus.FAILED);
            order.setStatus(OrderStatus.CANCELLED);
            restore(order);
        }
        return toView(p);
    }

    private Payment lockOwnedPayment(String email, UUID id) {
        Payment p = payments.lockById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (!p.getOrder().getOwner().getEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found");
        }
        return p;
    }

    private Api.PaymentView toView(Payment p) {
        return Views.payment(p, gateway.publicKeyId(), gateway.isLiveConfigured());
    }

    private String normalizeMethod(String candidate, String fallback) {
        String raw = (candidate == null || candidate.isBlank()) ? fallback : candidate;
        return raw.trim().toUpperCase(Locale.ROOT);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractPaymentEntity(Map<String, Object> root) {
        Object payload = root.get("payload");
        if (!(payload instanceof Map<?, ?> payloadMap)) return null;
        Object paymentObj = payloadMap.get("payment");
        if (!(paymentObj instanceof Map<?, ?> paymentMap)) return null;
        Object entityObj = paymentMap.get("entity");
        if (!(entityObj instanceof Map<?, ?> entityMap)) return null;
        return (Map<String, Object>) entityMap;
    }

    private void clearPurchasedCart(PurchaseOrder order) {
        carts.lockByOwnerId(order.getOwner().getId());
        carts.findForOwner(order.getOwner().getId()).ifPresent(cart -> {
            Set<UUID> purchased = new HashSet<>();
            order.getItems().forEach(i -> purchased.add(i.getProductId()));
            cart.getItems().removeIf(line -> purchased.contains(line.getProduct().getId()));
        });
    }

    private void restore(PurchaseOrder order) {
        Map<UUID, Product> found = new HashMap<>();
        products.lockAllByIds(order.getItems().stream().map(OrderLine::getProductId).toList())
                .forEach(p -> found.put(p.getId(), p));
        for (OrderLine line : order.getItems()) {
            Product product = found.get(line.getProductId());
            if (product != null) product.changeStock(line.getQuantity());
        }
    }
}
