package com.ecommerce.shop.service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

public final class PaymentSignatureUtil {
    private PaymentSignatureUtil() { }

    public static String hmacSha256Hex(String payload, String secret) {
        if (payload == null || secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("Payload and secret are required for HMAC signing");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(raw.length * 2);
            for (byte b : raw) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256 signature", ex);
        }
    }

    public static boolean constantTimeEquals(String expectedHex, String actualHex) {
        if (expectedHex == null || actualHex == null) return false;
        byte[] a = expectedHex.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        byte[] b = actualHex.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        return a.length > 0 && MessageDigest.isEqual(a, b);
    }

    public static boolean verifyOrderSignature(String gatewayOrderId, String gatewayPaymentId, String signature, String secret) {
        if (gatewayOrderId == null || gatewayPaymentId == null || signature == null || secret == null || secret.isBlank()) {
            return false;
        }
        String expected = hmacSha256Hex(gatewayOrderId + "|" + gatewayPaymentId, secret);
        return constantTimeEquals(expected, signature);
    }

    public static boolean verifyWebhookSignature(String rawBody, String signatureHeader, String webhookSecret) {
        if (rawBody == null || signatureHeader == null || webhookSecret == null || webhookSecret.isBlank()) {
            return false;
        }
        String expected = hmacSha256Hex(rawBody, webhookSecret);
        return constantTimeEquals(expected, signatureHeader);
    }
}
