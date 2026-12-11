package com.ecommerce.shop.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
public class RazorpayGatewayClient {
    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;
    private final String sandboxSigningKey;
    private final RestClient restClient;

    public RazorpayGatewayClient(
            @Value("${app.razorpay.key-id:}") String keyId,
            @Value("${app.razorpay.key-secret:}") String keySecret,
            @Value("${app.razorpay.webhook-secret:}") String webhookSecret,
            @Value("${app.razorpay.api-base:https://api.razorpay.com/v1}") String apiBase,
            @Value("${app.jwt.secret}") String jwtSecret) {
        this.keyId = keyId == null ? "" : keyId.trim();
        this.keySecret = keySecret == null ? "" : keySecret.trim();
        this.webhookSecret = webhookSecret == null ? "" : webhookSecret.trim();
        this.sandboxSigningKey = PaymentSignatureUtil.hmacSha256Hex("sandbox-gateway-signing-key", jwtSecret);
        this.restClient = RestClient.builder().baseUrl(apiBase).build();
    }

    public boolean isLiveConfigured() {
        return !keyId.isBlank() && !keySecret.isBlank();
    }

    public String publicKeyId() {
        return isLiveConfigured() ? keyId : null;
    }

    public String keySecret() {
        return keySecret;
    }

    public String webhookSecret() {
        return webhookSecret;
    }

    public String sandboxSigningKey() {
        return sandboxSigningKey;
    }

    public String createOrder(BigDecimal amountInInr, String receipt, UUID paymentId, UUID orderId) {
        if (!isLiveConfigured()) {
            throw new IllegalStateException("Razorpay credentials are not configured");
        }
        long amountPaise = amountInInr.movePointRight(2).longValueExact();
        String basicAuth = Base64.getEncoder().encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
        Map<String, Object> requestBody = Map.of(
                "amount", amountPaise,
                "currency", "INR",
                "receipt", receipt,
                "notes", Map.of("paymentId", paymentId.toString(), "orderId", orderId.toString())
        );

        try {
            Map<String, Object> response = restClient.post()
                    .uri("/orders")
                    .header(HttpHeaders.AUTHORIZATION, "Basic " + basicAuth)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            Object id = response == null ? null : response.get("id");
            if (id == null || id.toString().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment gateway returned an empty order ID");
            }
            return id.toString();
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to create Razorpay order right now");
        }
    }
}
