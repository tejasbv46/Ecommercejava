package com.ecommerce.shop.controller;

import com.ecommerce.shop.api.Api;
import com.ecommerce.shop.service.MockPaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final MockPaymentService payments;

    public PaymentController(MockPaymentService payments) {
        this.payments = payments;
    }

    @PostMapping("/initiate")
    @ResponseStatus(HttpStatus.CREATED)
    public Api.PaymentView initiate(Authentication auth, @Valid @RequestBody Api.InitiatePaymentRequest req) {
        return payments.initiate(auth.getName(), req.orderId());
    }

    @PostMapping("/{id}/gateway-order")
    public Api.PaymentView createGatewayOrder(
            Authentication auth,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) Api.GatewayOrderRequest req) {
        return payments.createGatewayOrder(auth.getName(), id, req == null ? null : req.method());
    }

    @PostMapping("/{id}/sandbox-authorize")
    public Api.SandboxAuthorizeResponse authorizeSandbox(
            Authentication auth,
            @PathVariable UUID id,
            @Valid @RequestBody Api.SandboxAuthorizeRequest req) {
        return payments.authorizeSandbox(auth.getName(), id, req);
    }

    @PostMapping("/{id}/verify")
    public Api.PaymentView verifyGatewayPayment(
            Authentication auth,
            @PathVariable UUID id,
            @Valid @RequestBody Api.GatewayVerifyRequest req) {
        return payments.verifyGatewayPayment(auth.getName(), id, req);
    }

    @PostMapping("/{id}/fail")
    public Api.PaymentView failGatewayPayment(
            Authentication auth,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) Api.GatewayFailRequest req) {
        return payments.failGatewayPayment(auth.getName(), id, req);
    }

    @PostMapping("/webhook/razorpay")
    @ResponseStatus(HttpStatus.OK)
    public Api.Message razorpayWebhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        payments.handleRazorpayWebhook(rawBody, signature);
        return new Api.Message("Webhook processed");
    }

    @PostMapping("/{id}/mock-process")
    public Api.PaymentView process(
            Authentication auth,
            @PathVariable UUID id,
            @Valid @RequestBody Api.MockPaymentRequest req) {
        return payments.process(auth.getName(), id, req.outcome());
    }

    @GetMapping("/{id}")
    public Api.PaymentView get(Authentication auth, @PathVariable UUID id) {
        return payments.get(auth.getName(), id);
    }
}
