package com.ecommerce.shop.controller;
import com.ecommerce.shop.api.Api;
import com.ecommerce.shop.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth; public AuthController(AuthService auth){this.auth=auth;}
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) public Api.AuthView register(@Valid @RequestBody Api.RegisterRequest request){return auth.register(request);}
    @PostMapping("/login") public Api.AuthView login(@Valid @RequestBody Api.LoginRequest request){return auth.login(request);}
}
