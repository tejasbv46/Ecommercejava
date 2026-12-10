package com.ecommerce.shop.controller;
import com.ecommerce.shop.api.Api;
import com.ecommerce.shop.service.MockPaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
@RestController @RequestMapping("/api/payments")
public class PaymentController {
    private final MockPaymentService payments; public PaymentController(MockPaymentService payments){this.payments=payments;}
    @PostMapping("/initiate") @ResponseStatus(HttpStatus.CREATED) public Api.PaymentView initiate(Authentication auth,@Valid @RequestBody Api.InitiatePaymentRequest req){return payments.initiate(auth.getName(),req.orderId());}
    @PostMapping("/{id}/mock-process") public Api.PaymentView process(Authentication auth,@PathVariable UUID id,@Valid @RequestBody Api.MockPaymentRequest req){return payments.process(auth.getName(),id,req.outcome());}
    @GetMapping("/{id}") public Api.PaymentView get(Authentication auth,@PathVariable UUID id){return payments.get(auth.getName(),id);}
}
