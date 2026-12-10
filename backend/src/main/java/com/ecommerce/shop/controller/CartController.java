package com.ecommerce.shop.controller;
import com.ecommerce.shop.api.Api;
import com.ecommerce.shop.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
@RestController @RequestMapping("/api/cart")
public class CartController {
    private final CartService carts; public CartController(CartService carts){this.carts=carts;}
    @GetMapping public Api.CartView view(Authentication auth){return carts.view(auth.getName());}
    @PostMapping("/items") @ResponseStatus(HttpStatus.CREATED) public Api.CartView add(Authentication auth,@Valid @RequestBody Api.CartAdd req){return carts.add(auth.getName(),req);}
    @PutMapping("/items/{itemId}") public Api.CartView update(Authentication auth,@PathVariable UUID itemId,@Valid @RequestBody Api.CartQuantity req){return carts.update(auth.getName(),itemId,req);}
    @DeleteMapping("/items/{itemId}") public Api.CartView remove(Authentication auth,@PathVariable UUID itemId){return carts.remove(auth.getName(),itemId);}
    @DeleteMapping public Api.CartView clear(Authentication auth){return carts.clear(auth.getName());}
}
