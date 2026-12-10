package com.ecommerce.shop.controller;
import com.ecommerce.shop.api.Api;
import com.ecommerce.shop.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orders; public OrderController(OrderService orders){this.orders=orders;}
    @PostMapping("/checkout") @ResponseStatus(HttpStatus.CREATED) public Api.OrderView checkout(Authentication auth,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody Api.CheckoutRequest req){return orders.checkout(auth.getName(),req.addressId(),key);}
    @GetMapping public List<Api.OrderView> history(Authentication auth){return orders.history(auth.getName());}
    @GetMapping("/{id}") public Api.OrderView get(Authentication auth,@PathVariable UUID id){return orders.get(auth.getName(),id);}
    @PatchMapping("/{id}/cancel") public Api.OrderView cancel(Authentication auth,@PathVariable UUID id){return orders.cancel(auth.getName(),id);}
}
